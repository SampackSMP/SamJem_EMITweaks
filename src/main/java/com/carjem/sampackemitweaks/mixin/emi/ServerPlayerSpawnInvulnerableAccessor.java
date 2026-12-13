package com.carjem.sampackemitweaks.mixin.emi;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The ticks of spawn protection a player has left (60 after joining or changing dimension), for
 * {@link ReceivingLevelScreenEmiHoldMixin}, which keeps it topped up while it holds the loading
 * screen in singleplayer.
 */
@Mixin(ServerPlayer.class)
public interface ServerPlayerSpawnInvulnerableAccessor {

    @Accessor("spawnInvulnerableTime")
    int sampack_emitweaks$getSpawnInvulnerableTime();

    @Accessor("spawnInvulnerableTime")
    void sampack_emitweaks$setSpawnInvulnerableTime(int ticks);
}
