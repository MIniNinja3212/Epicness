package com.advmultiplier;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.UUID;

@EventBusSubscriber(modid = AdvancementMultiplierMod.MOD_ID)
public class ModEvents {
    private static final int DROP_LIFESPAN_TICKS = 200;  // 10 seconds
    private static final int DEFAULT_LIFESPAN = 6000;    // vanilla 5 minutes
    private static final String KEEP_TAG = "advmult_keep";
    private static final long MAX_XP = 10_000_000L;

    // ---------------------------------------------------------------- advancements
    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Advancement adv = event.getAdvancement().value();
        // Ignore recipe unlocks (no display) and the automatic root tab advancements
        if (adv.display().isEmpty() || adv.parent().isEmpty()) return;

        int count = MultiplierData.get(player.getServer()).addAdvancement(player.getUUID());
        int mult = MultiplierData.multiplierFor(count);
        int until = MultiplierData.advancementsUntilDouble(count);
        if (MultiplierData.multiplierFor(count - 1) < mult) {
            player.sendSystemMessage(Component.literal("Your multiplier doubled! It is now x" + mult));
        } else if (until > 0) {
            player.sendSystemMessage(Component.literal(
                    until + " more advancement(s) until your multiplier doubles (currently x" + mult + ")"));
        }
    }

    // ---------------------------------------------------------------- multiplier display
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;
        MultiplierData data = MultiplierData.get(player.getServer());
        UUID id = player.getUUID();
        player.displayClientMessage(Component.literal(
                "Multiplier: x" + data.multiplier(id) + "  |  Advancements: " + data.getCount(id)), true);

        // Multishot is removed completely: strip it from anything in the inventory
        Holder<Enchantment> multishot = EnchantUtil.multishot(player.level().registryAccess());
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            EnchantUtil.stripMultishot(inv.getItem(i), multishot);
        }
    }

    // ---------------------------------------------------------------- instant eating
    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (event.getItem().has(DataComponents.FOOD)) {
            event.setDuration(1);
        }
    }

    // ---------------------------------------------------------------- eating enchants
    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getItem().has(DataComponents.FOOD)) return;

        int level = Math.min(EnchantUtil.MAX_LEVEL, MultiplierData.get(player.getServer()).multiplier(player.getUUID()));

        // Always inventory slot 1 (the first hotbar slot)
        ItemStack target = player.getInventory().getItem(0);
        if (target.isEmpty()) {
            player.sendSystemMessage(Component.literal("Slot 1 is empty, so nothing was enchanted."));
            return;
        }

        Holder<Enchantment> enchantment =
                EnchantUtil.randomEnchantment(player.level().registryAccess(), player.getRandom());
        if (enchantment == null) return;
        int newLevel = EnchantUtil.addLevels(target, enchantment, level);

        player.sendSystemMessage(
                Component.literal("Enchanted ").append(target.getHoverName()).append(": ")
                        .append(enchantment.value().description().copy()).append(" " + newLevel));
    }

    // ---------------------------------------------------------------- xp multiplier
    @SubscribeEvent
    public static void onXp(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Player) return;
        if (!(event.getAttackingPlayer() instanceof ServerPlayer player)) return;
        int mult = MultiplierData.get(player.getServer()).multiplier(player.getUUID());
        long xp = (long) event.getDroppedExperience() * mult;
        event.setDroppedExperience((int) Math.min(xp, MAX_XP));
    }

    // ---------------------------------------------------------------- 10 second item despawn
    @SubscribeEvent
    public static void onItemJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (event.getEntity() instanceof ItemEntity item && !item.getPersistentData().getBoolean(KEEP_TAG)) {
            item.lifespan = DROP_LIFESPAN_TICKS;
        }
    }

    /** Items a player deliberately throws away keep the normal 5 minute lifetime. */
    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        ItemEntity item = event.getEntity();
        item.getPersistentData().putBoolean(KEEP_TAG, true);
        item.lifespan = DEFAULT_LIFESPAN;
    }

    /** A dying player's inventory keeps the normal lifetime so it is not lost. */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        for (ItemEntity item : event.getDrops()) {
            item.getPersistentData().putBoolean(KEEP_TAG, true);
            item.lifespan = DEFAULT_LIFESPAN;
        }
    }
}
