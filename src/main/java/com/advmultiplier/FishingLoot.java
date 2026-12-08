package com.advmultiplier;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;

/** Every possible vanilla fishing catch, in the order the player gets them. */
public class FishingLoot {
    private static final Item[] ITEMS = {
            // fish
            Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH,
            // junk
            Items.LILY_PAD, Items.BOWL, Items.LEATHER, Items.LEATHER_BOOTS, Items.ROTTEN_FLESH,
            Items.STICK, Items.STRING, Items.POTION, Items.BONE, Items.INK_SAC, Items.TRIPWIRE_HOOK, Items.BAMBOO,
            // treasure
            Items.BOW, Items.FISHING_ROD, Items.ENCHANTED_BOOK, Items.NAME_TAG, Items.NAUTILUS_SHELL, Items.SADDLE
    };

    public static int size() {
        return ITEMS.length;
    }

    public static ItemStack create(int index, RegistryAccess access, RandomSource random) {
        Item item = ITEMS[Math.floorMod(index, ITEMS.length)];
        ItemStack stack = item == Items.POTION
                ? PotionContents.createItemStack(Items.POTION, Potions.WATER)
                : new ItemStack(item);

        if (item == Items.BOW || item == Items.FISHING_ROD || item == Items.ENCHANTED_BOOK) {
            Holder<Enchantment> enchantment = EnchantUtil.randomEnchantment(access, random);
            if (enchantment != null) {
                EnchantUtil.addLevels(stack, enchantment, 1 + random.nextInt(enchantment.value().getMaxLevel()));
            }
        }
        return stack;
    }
}
