package com.carjem.sampackemitweaks.mixin.compat;

import com.carjem.sampackemitweaks.compat.SharedTagStacks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ingredients' cached item arrays share one plain stack per item; see {@link SharedTagStacks}.
 *
 * ModernFix's faster_ingredients overwrites Ingredient.getItems(). For an ingredient that is a
 * single tag it builds the array itself, a new ItemStack per tag member, without asking
 * TagValue.getItems(), and every array it builds goes through this soft reference before getItems()
 * returns it. Swapping the stacks here, in place, covers every cached array, whichever way
 * ModernFix built it. Without ModernFix there is no such class and this does nothing.
 */
@Mixin(targets = "org.embeddedt.modernfix.neoforge.recipe.IngredientItemStacksSoftReference", remap = false)
public class ModernFixIngredientStacksShareMixin {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void sampack_emitweaks$sharePlainStacks(Ingredient ingredient, ItemStack[] stacks, CallbackInfo ci) {
        if (SharedTagStacks.ENABLED && stacks != null) {
            SharedTagStacks.sharePlain(stacks);
        }
    }
}
