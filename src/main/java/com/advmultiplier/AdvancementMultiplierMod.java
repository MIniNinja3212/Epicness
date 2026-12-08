package com.advmultiplier;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

@Mod(AdvancementMultiplierMod.MOD_ID)
public class AdvancementMultiplierMod {
    public static final String MOD_ID = "advmultiplier";

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);

    public static final Supplier<MapCodec<MultiplyDropsModifier>> MULTIPLY_DROPS =
            LOOT_MODIFIERS.register("multiply_drops", () -> MultiplyDropsModifier.CODEC);

    public AdvancementMultiplierMod(IEventBus modBus) {
        LOOT_MODIFIERS.register(modBus);
    }
}
