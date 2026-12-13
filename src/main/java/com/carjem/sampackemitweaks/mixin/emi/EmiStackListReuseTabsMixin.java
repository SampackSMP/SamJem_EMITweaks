package com.carjem.sampackemitweaks.mixin.emi;

import com.carjem.sampackemitweaks.pristine.PristineTabs;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.emi.registry.EmiStackList;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Skips EMI's trip to the client thread for the creative tabs when they are already built.
 *
 * EmiStackList.reload() runs on EMI's reload worker. To index by creative tab it submits a task
 * to the client thread that builds every tab with (enabled features, no permissions, the level's
 * registries) and returns each tab's search-tab items, then waits for it ("Reloading item groups
 * on client thread"). On joining a world the game has already built every tab with those same
 * parameters, so ModernFix's build memo turns the builds into no-ops. The ~7 s that remain are
 * the worker waiting in the client thread's queue while the world loads.
 *
 * When {@link PristineTabs} holds a build of every tab with the same parameters, the map is made
 * from those records here, on the worker, and the client thread is never asked.
 * {@link EmiStackListPristineTabsMixin} already makes EMI read each tab's items from those records,
 * so the index is the same either way. Otherwise EMI submits its task as before.
 *
 * {@code -Dsampack_emitweaks.reuseTabs=false} always submits.
 */
@Mixin(value = EmiStackList.class, remap = false)
public class EmiStackListReuseTabsMixin {

    @Unique
    private static final boolean sampack_emitweaks$reuseTabs =
            !"false".equals(System.getProperty("sampack_emitweaks.reuseTabs"));

    @WrapOperation(
            method = "reload",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;submit(Ljava/util/function/Supplier;)Ljava/util/concurrent/CompletableFuture;"),
            require = 0)
    private static CompletableFuture<?> sampack_emitweaks$reuseBuiltTabs(
            Minecraft minecraft, Supplier<?> task, Operation<CompletableFuture<?>> original,
            @Local CreativeModeTab.ItemDisplayParameters parameters) {
        if (sampack_emitweaks$reuseTabs) {
            Map<CreativeModeTab, Collection<ItemStack>> built = PristineTabs.searchItemsBuiltWith(parameters);
            if (built != null) {
                return CompletableFuture.completedFuture(built);
            }
        }
        return original.call(minecraft, task);
    }
}
