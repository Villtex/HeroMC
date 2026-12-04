package slimeknights.tconstruct.shared;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.minecraft.core.registries.Registries;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.gadgets.TinkerGadgets;
import slimeknights.tconstruct.world.TinkerWorld;

/**
 * Port 26.3: the 1.20.1 {@code FurnaceFuelBurnTimeEvent} (blazing blood bucket, 30000) and {@code ComposterBlock.add}
 * calls are item components now ({@code cooking_fuel}, {@code compostable}) with a key into the data registry
 * {@code context_int_provider} (files in {@code data/tconstruct3/context_int_provider}). Components cannot be switched by
 * world type; the items are not obtainable in Hexxit Legacy anyway.
 */
public class TinkerItemComponents {
  /** 150% of a lava bucket, like the original */
  private static final ResourceKey<ContextIntProvider> BLAZING_BLOOD_TIME = key("cooking/time_blazing_blood_bucket");
  private static final ResourceKey<ContextIntProvider> CHANCE_35 = key("compostable/chance_35");
  private static final ResourceKey<ContextIntProvider> CHANCE_40 = key("compostable/chance_40");

  private static ResourceKey<ContextIntProvider> key(String path) {
    return ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, TConstruct.getResource(path));
  }

  private static void compost(ModifyDefaultComponentsEvent event, ResourceKey<ContextIntProvider> chance, ItemLike item) {
    event.modify(item, (builder, context, unused) -> builder.set(DataComponents.COMPOSTABLE, new Compostable(chance)));
  }

  public static void register(ModifyDefaultComponentsEvent event) {
    event.modify(TinkerFluids.blazingBlood.asItem(), (builder, context, unused) -> builder.set(DataComponents.COOKING_FUEL,
      new CookingFuel(BLAZING_BLOOD_TIME, ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)));

    TinkerWorld.slimeLeaves.forEach((type, block) -> compost(event, type.isNether() ? ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH : CHANCE_35, block));
    TinkerWorld.slimeSapling.forEach(block -> compost(event, CHANCE_35, block));
    TinkerWorld.slimeTallGrass.forEach(block -> compost(event, CHANCE_35, block));
    TinkerWorld.slimeFern.forEach(block -> compost(event, ContextIntProviders.COMPOSTABLE_MEDIUM, block));
    TinkerWorld.slimeGrassSeeds.forEach(item -> compost(event, CHANCE_35, item));
    compost(event, ContextIntProviders.COMPOSTABLE_LOW_MEDIUM, TinkerWorld.skySlimeVine);
    compost(event, ContextIntProviders.COMPOSTABLE_LOW_MEDIUM, TinkerWorld.enderSlimeVine);
    compost(event, CHANCE_40, TinkerWorld.enderbarkRoots);
    TinkerGadgets.cake.forEach(block -> compost(event, ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE, block));
    compost(event, ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE, TinkerGadgets.magmaCake);
  }
}
