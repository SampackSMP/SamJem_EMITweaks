package com.carjem.sampackemitweaks.mixin.emi;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.search.EmiSearch;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Leaves tooltips out of EMI's search index.
 *
 * EmiSearch.bake() builds every indexed stack's full tooltip (getTooltipText) and files each line
 * in the {@code tooltips} suffix array. That is a tooltip build for every stack in the index, with
 * every mod's tooltip hooks, and is most of the bake's ~12 s. Plain searches here no longer
 * match tooltips ({@link EmiConfigSearchDefaultsMixin}), so only {@code $} queries read the
 * array; they now find nothing.
 *
 * {@code -Dsampack_emitweaks.searchTooltips=true} restores EMI's own indexing.
 */
@Mixin(value = EmiSearch.class, remap = false)
public class EmiSearchNoTooltipsMixin {

    @Unique
    private static final boolean sampack_emitweaks$indexTooltips = Boolean.getBoolean("sampack_emitweaks.searchTooltips");

    @WrapOperation(
            method = "bake",
            at = @At(value = "INVOKE", target = "Ldev/emi/emi/api/stack/EmiStack;getTooltipText()Ljava/util/List;"))
    private static List<Component> sampack_emitweaks$noTooltips(EmiStack stack, Operation<List<Component>> original) {
        return sampack_emitweaks$indexTooltips ? original.call(stack) : List.of();
    }
}
