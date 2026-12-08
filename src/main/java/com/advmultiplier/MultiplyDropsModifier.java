package com.advmultiplier;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** Multiplies block, mob and fishing drops by the multiplier of the player who caused them. */
public class MultiplyDropsModifier extends LootModifier {
    public static final MapCodec<MultiplyDropsModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            codecStart(inst).apply(inst, MultiplyDropsModifier::new));

    /** Safety: at most this many full stacks come out of one original drop (prevents lag). */
    private static final int MAX_STACKS_PER_DROP = 64;

    public MultiplyDropsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        String path = context.getQueriedLootTableId().getPath();
        boolean block = path.startsWith("blocks/");
        boolean mob = path.startsWith("entities/");
        boolean fishing = path.equals("gameplay/fishing");
        if (!block && !mob && !fishing) return generatedLoot;

        ServerPlayer player = null;
        if (fishing) {
            Entity e = context.getParamOrNull(LootContextParams.THIS_ENTITY);
            if (e instanceof FishingHook hook && hook.getPlayerOwner() instanceof ServerPlayer sp) {
                player = sp;
            } else if (context.getParamOrNull(LootContextParams.ATTACKING_ENTITY) instanceof ServerPlayer sp) {
                player = sp;
            }
        } else if (block) {
            Entity e = context.getParamOrNull(LootContextParams.THIS_ENTITY);
            if (e instanceof ServerPlayer sp) player = sp;
        } else {
            Player p = context.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER);
            if (p instanceof ServerPlayer sp) {
                player = sp;
            } else {
                Entity e = context.getParamOrNull(LootContextParams.ATTACKING_ENTITY);
                if (e instanceof ServerPlayer sp) player = sp;
            }
        }
        if (player == null) return generatedLoot; // not caused by a player: vanilla drops

        MultiplierData data = MultiplierData.get(context.getLevel().getServer());
        int multiplier = data.multiplier(player.getUUID());

        if (fishing) {
            // Instead of one random catch, cycle through every possible catch, one per cast.
            int index = data.nextFishIndex(player.getUUID());
            ItemStack catchStack = FishingLoot.create(index, context.getLevel().registryAccess(), context.getRandom());
            ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
            addMultiplied(result, catchStack, multiplier);
            return result;
        }

        if (mob && path.startsWith("entities/sheep")) {
            generatedLoot.add(new ItemStack(Items.STRING)); // extra string, multiplied below
        }

        if (multiplier <= 1) return generatedLoot;

        ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
        for (ItemStack stack : generatedLoot) {
            addMultiplied(result, stack, multiplier);
        }
        return result;
    }

    private static void addMultiplied(ObjectArrayList<ItemStack> out, ItemStack stack, int multiplier) {
        if (stack.isEmpty()) return;
        int max = stack.getMaxStackSize();
        long total = Math.min((long) stack.getCount() * multiplier, (long) max * MAX_STACKS_PER_DROP);
        while (total > 0) {
            int n = (int) Math.min(total, max);
            out.add(stack.copyWithCount(n));
            total -= n;
        }
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
