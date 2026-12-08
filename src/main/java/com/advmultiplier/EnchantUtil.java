package com.advmultiplier;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;

public class EnchantUtil {
    public static final int MAX_LEVEL = 255; // Minecraft 1.21.1 hard limit per enchantment

    private static DataComponentType<ItemEnchantments> typeFor(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS;
    }

    /** Random enchantment from the registry. Multishot is never picked. */
    public static Holder<Enchantment> randomEnchantment(RegistryAccess access, RandomSource random) {
        Registry<Enchantment> registry = access.registryOrThrow(Registries.ENCHANTMENT);
        List<Holder.Reference<Enchantment>> pool = registry.holders()
                .filter(h -> !h.is(Enchantments.MULTISHOT))
                .toList();
        if (pool.isEmpty()) return null;
        return pool.get(random.nextInt(pool.size()));
    }

    /** Adds levels on top of whatever is already there (stacking). Returns the new level. */
    public static int addLevels(ItemStack stack, Holder<Enchantment> enchantment, int levels) {
        DataComponentType<ItemEnchantments> type = typeFor(stack);
        ItemEnchantments.Mutable mutable =
                new ItemEnchantments.Mutable(stack.getOrDefault(type, ItemEnchantments.EMPTY));
        int newLevel = Math.min(MAX_LEVEL, mutable.getLevel(enchantment) + levels);
        mutable.set(enchantment, newLevel);
        stack.set(type, mutable.toImmutable());
        return newLevel;
    }

    public static Holder<Enchantment> multishot(RegistryAccess access) {
        return access.registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.MULTISHOT);
    }

    /** Removes Multishot from a stack if it has it. */
    public static void stripMultishot(ItemStack stack, Holder<Enchantment> multishot) {
        if (stack.isEmpty()) return;
        for (DataComponentType<ItemEnchantments> type :
                List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
            ItemEnchantments current = stack.get(type);
            if (current != null && current.getLevel(multishot) > 0) {
                ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
                mutable.set(multishot, 0);
                stack.set(type, mutable.toImmutable());
            }
        }
    }
}
