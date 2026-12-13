package com.carjem.sampackemitweaks.mixin.compat;

import com.carjem.sampackemitweaks.compat.SharedTagStacks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Collection;

/** Tag ingredients share their tag's stacks; see {@link SharedTagStacks}. */
@Mixin(Ingredient.TagValue.class)
public class IngredientTagValueShareMixin {

    @WrapMethod(method = "getItems")
    private Collection<ItemStack> sampack_emitweaks$sharedStacks(Operation<Collection<ItemStack>> original) {
        if (!SharedTagStacks.ENABLED) {
            return original.call();
        }
        return SharedTagStacks.get(((Ingredient.TagValue) (Object) this).tag(), original::call);
    }
}
