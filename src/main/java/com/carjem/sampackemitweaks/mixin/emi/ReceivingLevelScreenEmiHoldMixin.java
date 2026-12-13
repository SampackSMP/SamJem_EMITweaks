package com.carjem.sampackemitweaks.mixin.emi;

import java.util.function.BooleanSupplier;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.emi.emi.registry.EmiRecipes;
import dev.emi.emi.runtime.EmiReloadManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps "Loading terrain..." up after joining a world until EMI has finished loading.
 * <p>
 * EMI reloads on its own thread once the server's recipes and tags have arrived, which is only
 * after the join: in this pack that is ~25 s of work (plugins, the recipe index, search) that
 * used to run while the player was already in the world, next to chunk building. Holding the
 * loading screen moves it there: the world keeps loading behind the screen (the client keeps
 * ticking, rendering and receiving chunks), and the player gets in with EMI ready. The screen
 * shows EMI's current step under its title.
 * <p>
 * Only when vanilla would close the screen (level received, or its 30 s limit) and EMI is still
 * loading or hasn't started; never longer than {@code -Dsampack_emitweaks.emiLoadingHoldSeconds}
 * (default 90) after the screen opened. A dimension change doesn't reload EMI, so it never
 * holds there. Off with {@code -Dsampack_emitweaks.holdLoadingForEmi=false}.
 * <p>
 * Singleplayer only. The screen doesn't pause the integrated server, and a joining player is only
 * protected for 60 ticks, so while it holds this keeps the player's spawn protection topped up to
 * those 60 ticks; once the screen closes the player has the usual 3 s. A remote server can't be
 * asked for that, so on one the screen closes when vanilla closes it.
 */
@Mixin(ReceivingLevelScreen.class)
public abstract class ReceivingLevelScreenEmiHoldMixin extends Screen {

    @Unique
    private static final boolean sampack_emitweaks$enabled =
        !"false".equalsIgnoreCase(System.getProperty("sampack_emitweaks.holdLoadingForEmi"));

    @Unique
    private static final long sampack_emitweaks$capMillis =
        1000L * Long.getLong("sampack_emitweaks.emiLoadingHoldSeconds", 90L);

    @Shadow
    @Final
    private long createdAt;

    @Shadow
    @Final
    private BooleanSupplier levelReceived;

    @Unique
    private static final Logger sampack_emitweaks$LOG = LoggerFactory.getLogger("Sampack EMI Tweaks");

    @Unique
    private boolean sampack_emitweaks$holding;

    @Unique
    private long sampack_emitweaks$holdStart;

    protected ReceivingLevelScreenEmiHoldMixin(Component title) {
        super(title);
    }

    @Unique
    private static boolean sampack_emitweaks$emiBusy() {
        return !EmiReloadManager.isLoaded() || EmiRecipes.activeWorker != null;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void sampack_emitweaks$waitForEmi(CallbackInfo ci) {
        if (!sampack_emitweaks$enabled) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean vanillaWouldClose = this.levelReceived.getAsBoolean() || now > this.createdAt + 30000L;
        if (!vanillaWouldClose) {
            return;
        }
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null && sampack_emitweaks$emiBusy() && now < this.createdAt + sampack_emitweaks$capMillis) {
            if (!sampack_emitweaks$holding) {
                sampack_emitweaks$holding = true;
                sampack_emitweaks$holdStart = now;
            }
            sampack_emitweaks$keepProtected(server);
            ci.cancel();
        } else if (sampack_emitweaks$holding) {
            sampack_emitweaks$holding = false;
            sampack_emitweaks$LOG.info("Held the loading screen {} ms for EMI ({})", now - sampack_emitweaks$holdStart,
                sampack_emitweaks$emiBusy() ? "gave up: hold limit reached" : "EMI ready");
        }
    }

    /** Tops the player's spawn protection back up to its usual 60 ticks, on the server thread. */
    @Unique
    private static void sampack_emitweaks$keepProtected(IntegratedServer server) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        UUID id = Minecraft.getInstance().player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                ServerPlayerSpawnInvulnerableAccessor protection = (ServerPlayerSpawnInvulnerableAccessor) player;
                protection.sampack_emitweaks$setSpawnInvulnerableTime(
                    Math.max(protection.sampack_emitweaks$getSpawnInvulnerableTime(), 60));
            }
        });
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void sampack_emitweaks$drawEmiStep(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        if (!sampack_emitweaks$holding) {
            return;
        }
        Component step = EmiReloadManager.getStatus() == 1 ? EmiReloadManager.reloadStep : null;
        Component line = step == null || step.getString().isEmpty()
            ? Component.literal("Waiting for EMI...")
            : Component.literal("EMI: ").append(step);
        graphics.drawCenteredString(this.font, line, this.width / 2, this.height / 2 - 30, 0xA0A0A0);
    }
}
