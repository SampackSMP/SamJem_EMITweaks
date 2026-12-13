package com.carjem.sampackemitweaks.compat;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * One set of item stacks per item tag, shared by every tag ingredient that names it.
 *
 * Ingredient.TagValue.getItems() makes a new ItemStack for each item in the tag on every call, and
 * every tag ingredient keeps the result (ModernFix holds each ingredient's getItems() array behind
 * a soft reference that a roomy heap never clears). Each of the pack's ~110,000 ingredients thus
 * kept its own copies: 4.2 million stacks, ~400 MB, nearly all of them repeats of the same few
 * thousand items. Here each tag's stacks are made once, and an item's plain stack (count 1, no
 * components of its own) is the same object in every tag. Each caller still gets a list of its
 * own.
 *
 * The stacks are shared, so a caller that changed one would change it for every recipe. Nothing in
 * vanilla does. {@code -Dsampack_emitweaks.shareIngredientStacks=false} makes them per-call again.
 *
 * ModernFix builds single-tag ingredients' arrays without asking TagValue; those get the shared
 * plain stacks through {@link #sharePlain} instead
 * ({@link com.carjem.sampackemitweaks.mixin.compat.ModernFixIngredientStacksShareMixin}).
 *
 * The tag lists are cleared whenever tags reload, on either side. A result worked out across a
 * clear is used once and not kept, so a cached list never outlives the tags it came from.
 */
public final class SharedTagStacks {
    public static final boolean ENABLED = !"false".equals(System.getProperty("sampack_emitweaks.shareIngredientStacks"));

    private static final Map<TagKey<Item>, List<ItemStack>> TAGS = new ConcurrentHashMap<>();
    private static final Map<Item, ItemStack> PLAIN = new ConcurrentHashMap<>();
    private static volatile int generation;

    private SharedTagStacks() {
    }

    /** The tag's stacks in a new list; {@code build} is TagValue's own getItems(). */
    public static Collection<ItemStack> get(TagKey<Item> tag, Supplier<Collection<ItemStack>> build) {
        List<ItemStack> shared = TAGS.get(tag);
        if (shared == null) {
            int seen = generation;
            Collection<ItemStack> built = build.get();
            List<ItemStack> stacks = new ArrayList<>(built.size());
            for (ItemStack stack : built) {
                stacks.add(stack.getCount() == 1 && stack.isComponentsPatchEmpty()
                        ? PLAIN.computeIfAbsent(stack.getItem(), item -> stack)
                        : stack);
            }
            shared = List.copyOf(stacks);
            if (seen == generation) {
                List<ItemStack> raced = TAGS.putIfAbsent(tag, shared);
                if (raced != null) {
                    shared = raced;
                }
            }
        }
        return new ArrayList<>(shared);
    }

    /**
     * Puts each item's shared plain stack in place of the plain stacks in {@code stacks}, in place.
     * For the arrays ModernFix builds itself for single-tag ingredients, which never ask TagValue.
     */
    public static void sharePlain(ItemStack[] stacks) {
        for (int i = 0; i < stacks.length; i++) {
            ItemStack stack = stacks[i];
            if (stack != null && stack.getCount() == 1 && stack.isComponentsPatchEmpty()) {
                stacks[i] = PLAIN.computeIfAbsent(stack.getItem(), item -> stack);
            }
        }
    }

    /** An item's plain stack does not depend on tags, so {@link #PLAIN} is kept. */
    public static void clear() {
        generation++;
        TAGS.clear();
    }
}
