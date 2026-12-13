package com.carjem.sampackemitweaks.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Leaves Twilight Forest's uncrafting recipes out of EMI.
 *
 * TFEmiCompat.register turns every crafting recipe the Uncrafting Table could reverse into an
 * EmiUncraftingRecipe: thousands of copies of the crafting recipes, run backwards. Building them
 * is ~5 s of every EMI reload and they hold ~160 MB. The table itself is untouched and still
 * uncrafts in game; only EMI's Uncrafting category is empty.
 *
 * {@code -Dsampack_emitweaks.twilightUncrafting=true} shows them again.
 */
@Mixin(targets = "twilightforest.compat.emi.TFEmiCompat", remap = false)
public class TwilightUncraftingEmiMixin {

    @Unique
    private static final boolean sampack_emitweaks$showUncrafting = Boolean.getBoolean("sampack_emitweaks.twilightUncrafting");

    @WrapOperation(
            method = "register",
            at = @At(value = "INVOKE",
                    target = "Ltwilightforest/compat/RecipeViewerConstants;getAllUncraftingRecipes(Lnet/minecraft/world/item/crafting/RecipeManager;)Ljava/util/List;"))
    private List<?> sampack_emitweaks$noUncrafting(RecipeManager recipes, Operation<List<?>> original) {
        return sampack_emitweaks$showUncrafting ? original.call(recipes) : List.of();
    }
}
