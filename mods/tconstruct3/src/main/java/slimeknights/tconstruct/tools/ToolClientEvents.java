package slimeknights.tconstruct.tools;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseEffects;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import slimeknights.tconstruct.library.client.item.ModifiableCrossbowClientExtension;
import slimeknights.tconstruct.library.client.item.ModifiableItemClientExtension;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableCrossbowItem;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableLauncherItem;
import slimeknights.tconstruct.tools.client.HelmetChargingClientExtension;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.client.ResourceColorManager;
import slimeknights.mantle.client.SafeClientAccess;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.mantle.data.listener.ISafeManagerReloadListener;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager;
import slimeknights.tconstruct.library.client.armor.TinkerArmorLayer;
import slimeknights.tconstruct.library.client.armor.texture.TrimArmorTextureSupplier;
import slimeknights.tconstruct.library.client.materials.MaterialTooltipCache;
import slimeknights.tconstruct.library.client.particle.AttackParticle;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.modifiers.modules.technical.ArmorStatModule;
import slimeknights.tconstruct.library.tools.capability.TinkerDataKeys;
import slimeknights.tconstruct.library.tools.item.armor.ModifiableArmorItem;
import slimeknights.tconstruct.library.tools.item.armor.MultilayerArmorItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.library.utils.HarvestTiers;
import slimeknights.tconstruct.library.utils.Util;
import slimeknights.tconstruct.shared.TinkerAttributes;
import slimeknights.tconstruct.shared.TinkerEffects;
import slimeknights.tconstruct.tools.client.CrystalshotRenderer;
import slimeknights.tconstruct.tools.client.FluidEffectProjectileRenderer;
import slimeknights.tconstruct.tools.client.material.CombatFishingHookRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownShurikenRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownToolRenderer;
import slimeknights.tconstruct.tools.item.ModifierCrystalItem;
import slimeknights.tconstruct.tools.item.SlimeskullItem;
import slimeknights.tconstruct.tools.logic.DoubleJumpHandler;
import slimeknights.tconstruct.tools.logic.InteractionHandler;
import slimeknights.tconstruct.tools.network.TinkerControlPacket;

import static slimeknights.tconstruct.TConstruct.getResource;

/**
 * Client events of the tools.
 * <p>Port (Teil 27h2) of the 1.20.1 {@code ToolClientEvents}: listeners on the mod bus are added in {@link #init}. Item
 * properties and item colors of the tools are part of the item model definitions (27f2, {@code TinkerItemProperties},
 * {@code ToolModel}); the modifier crystal tint is the item tint source {@link ModifierCrystalTint}. Armor models are
 * drawn by {@link TinkerArmorLayer}.
 */
public final class ToolClientEvents {
  private ToolClientEvents() {}

  /** Category of the Tinkers key bindings */
  private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(getResource("tconstruct"));
  /** Keybinding for interacting using a helmet */
  private static final KeyMapping HELMET_INTERACT = new KeyMapping(TConstruct.makeTranslationKey("key", "helmet_interact"), KeyConflictContext.IN_GAME, InputConstants.getKey("key.keyboard.z"), CATEGORY);
  /** Keybinding for interacting using leggings */
  private static final KeyMapping LEGGINGS_INTERACT = new KeyMapping(TConstruct.makeTranslationKey("key", "leggings_interact"), KeyConflictContext.IN_GAME, InputConstants.getKey("key.keyboard.i"), CATEGORY);

  /** Listener to clear modifier cache */
  private static final ISafeManagerReloadListener MODIFIER_RELOAD_LISTENER = manager -> {
    ModifierManager.INSTANCE.getAllValues().forEach(modifier -> modifier.clearCache(PackType.CLIENT_RESOURCES));
  };

  /** Called by the TConstruct constructor on the client */
  public static void init(IEventBus modBus) {
    modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, ToolClientEvents::registerRenderers);
    modBus.addListener(EntityRenderersEvent.AddLayers.class, TinkerArmorLayer::addLayers);
    modBus.addListener(AddClientReloadListenersEvent.class, ToolClientEvents::addResourceListener);
    modBus.addListener(RegisterKeyMappingsEvent.class, ToolClientEvents::registerKeyBinding);
    modBus.addListener(RegisterParticleProvidersEvent.class, ToolClientEvents::registerParticleFactories);
    modBus.addListener(RegisterMenuScreensEvent.class, ToolClientEvents::registerScreens);
    modBus.addListener(RegisterColorHandlersEvent.ItemTintSources.class, event -> event.register(getResource("modifier_crystal"), ModifierCrystalTint.MAP_CODEC));
    modBus.addListener(FMLClientSetupEvent.class, ToolClientEvents::clientSetupEvent);
    modBus.addListener(RegisterClientExtensionsEvent.class, ToolClientEvents::registerClientExtensions);
    NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Pre.class, ToolClientEvents::handleKeyBindings);
    NeoForge.EVENT_BUS.addListener(MovementInputUpdateEvent.class, ToolClientEvents::handleInput);
  }

  private static void addResourceListener(AddClientReloadListenersEvent event) {
    MaterialTooltipCache.init(event);
    event.addListener(getResource("modifier_client_cache"), MODIFIER_RELOAD_LISTENER);
    event.addListener(getResource("slimeskull_models"), slimeknights.tconstruct.tools.client.SlimeskullArmorModel.RELOAD_LISTENER);
    event.addListener(getResource("harvest_tiers"), HarvestTiers.RELOAD_LISTENER);
    ArmorModelManager.init(event);
    event.addListener(getResource("trim_armor_textures"), TrimArmorTextureSupplier.CACHE_INVALIDATOR);
  }

  private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerEntityRenderer(TinkerTools.indestructibleItem.get(), ItemEntityRenderer::new);
    event.registerEntityRenderer(TinkerTools.crystalshotEntity.get(), CrystalshotRenderer::new);
    event.registerEntityRenderer(TinkerTools.fishingHook.get(), CombatFishingHookRenderer::new);
    // TODO: config option for vanilla style renderer?
    event.registerEntityRenderer(TinkerTools.materialArrow.get(), ThrownToolRenderer::new);
    event.registerEntityRenderer(TinkerTools.thrownShuriken.get(), ThrownShurikenRenderer::new);
    event.registerEntityRenderer(TinkerTools.thrownTool.get(), ThrownToolRenderer::new);
    event.registerEntityRenderer(TinkerModifiers.fluidSpitEntity.get(), FluidEffectProjectileRenderer::new);
    event.registerEntityRenderer(TinkerModifiers.fireball.get(), context -> new ThrownItemRenderer<>(context, 0.75f, true));
  }

  private static void registerKeyBinding(RegisterKeyMappingsEvent event) {
    event.registerCategory(CATEGORY);
    event.register(HELMET_INTERACT);
    event.register(LEGGINGS_INTERACT);
  }

  /** 1.20.1 {@code initializeClient} of the modifiable items and the helmet charging effect */
  private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
    List<Item> held = new ArrayList<>();
    List<Item> crossbows = new ArrayList<>();
    for (Item item : BuiltInRegistries.ITEM) {
      if (item instanceof ModifiableCrossbowItem) {
        crossbows.add(item);
      } else if (item instanceof ModifiableItem || item instanceof ModifiableLauncherItem) {
        held.add(item);
      }
    }
    event.registerItem(ModifiableItemClientExtension.INSTANCE, held.toArray(Item[]::new));
    event.registerItem(ModifiableCrossbowClientExtension.INSTANCE, crossbows.toArray(Item[]::new));
    event.registerMobEffect(new HelmetChargingClientExtension(), TinkerModifiers.helmetCharging.get());
  }

  private static void registerScreens(RegisterMenuScreensEvent event) {
    event.register(TinkerTools.toolContainer.get(), slimeknights.tconstruct.tools.client.ToolContainerScreen::new);
  }

  private static void registerParticleFactories(RegisterParticleProvidersEvent event) {
    event.registerSpriteSet(TinkerTools.hammerAttackParticle.get(), AttackParticle.Factory::new);
    event.registerSpriteSet(TinkerTools.axeAttackParticle.get(), AttackParticle.Factory::new);
    event.registerSpriteSet(TinkerTools.bonkAttackParticle.get(), AttackParticle.Factory::new);
  }

  private static void clientSetupEvent(FMLClientSetupEvent event) {
    event.enqueueWork(() -> {
      // armor models (1.20.1 initializeClient of MultilayerArmorItem and SlimeskullItem)
      for (ModifiableArmorItem item : TinkerTools.travelersGear.values()) registerArmorModel(item);
      for (ModifiableArmorItem item : TinkerTools.plateArmor.values()) registerArmorModel(item);
      for (ModifiableArmorItem item : TinkerTools.slimesuit.values()) registerArmorModel(item);
      registerArmorModel(TinkerTools.slimeWings.get());
      slimeknights.tconstruct.tools.client.SlimeskullArmorModel.registerVanillaHeads();
    });
  }

  /** Registers the armor model dispatcher of an armor item */
  private static void registerArmorModel(ModifiableArmorItem item) {
    if (item instanceof SlimeskullItem skull) {
      ArmorModelManager.registerDispatcher(item, new slimeknights.tconstruct.tools.client.SlimeskullArmorModel.Dispatcher(skull.getName()));
    } else if (item instanceof MultilayerArmorItem multilayer) {
      ArmorModelManager.registerDispatcher(item, new ArmorModelManager.Named(multilayer.getName()));
    }
  }

  // values to check if a key was being pressed last tick, safe as a static value as we only care about a single player client side
  /** If true, we were jumping last tick */
  private static boolean wasJumping = false;
  /** If true, we were interacting with helmet last tick */
  private static boolean wasHelmetInteracting = false;
  /** If true, we were interacting with leggings last tick */
  private static boolean wasLeggingsInteracting = false;

  /** Called on player tick to handle keybinding presses */
  private static void handleKeyBindings(PlayerTickEvent.Pre event) {
    Minecraft minecraft = Minecraft.getInstance();
    Player player = event.getEntity();
    if (minecraft.player != null && minecraft.player == player && player.level().isClientSide() && !player.isSpectator()) {

      // jumping in mid air for double jump
      // ensure we pressed the key since the last tick, holding should not use all your jumps at once
      boolean isJumping = minecraft.options.keyJump.isDown();
      if (!wasJumping && isJumping) {
        if (TinkerEffects.antigravity.get().antigravityJump(player)) {
          TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.ANTIGRAVITY_JUMP);
        }
        else if (DoubleJumpHandler.extraJump(player)) {
          TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.DOUBLE_JUMP);
        }
      }
      wasJumping = isJumping;

      // helmet interaction
      boolean isHelmetInteracting = HELMET_INTERACT.isDown();
      if (!wasHelmetInteracting && isHelmetInteracting) {
        TooltipKey key = SafeClientAccess.getTooltipKey();
        if (InteractionHandler.startArmorInteract(player, EquipmentSlot.HEAD, key)) {
          TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.getStartHelmetInteract(key));
        }
      }
      if (wasHelmetInteracting && !isHelmetInteracting) {
        if (InteractionHandler.stopArmorInteract(player, EquipmentSlot.HEAD)) {
          TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.STOP_HELMET_INTERACT);
        }
      }

      // leggings interaction
      boolean isLeggingsInteract = LEGGINGS_INTERACT.isDown();
      if (!wasLeggingsInteracting && isLeggingsInteract) {
        TooltipKey key = SafeClientAccess.getTooltipKey();
        if (InteractionHandler.startArmorInteract(player, EquipmentSlot.LEGS, key)) {
          TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.getStartLeggingsInteract(key));
        }
      }
      if (wasLeggingsInteracting && !isLeggingsInteract) {
        if (InteractionHandler.stopArmorInteract(player, EquipmentSlot.LEGS)) {
          TinkerNetwork.getInstance().sendToServer(TinkerControlPacket.STOP_LEGGINGS_INTERACT);
        }
      }

      wasHelmetInteracting = isHelmetInteracting;
      wasLeggingsInteracting = isLeggingsInteract;
    }
  }

  /**
   * Item use speed. Port 26.3: the player scales the move vector by the speed multiplier of the {@link UseEffects}
   * component (default 20%) after this event, so the vector is divided by it instead of multiplied by 5.
   */
  private static void handleInput(MovementInputUpdateEvent event) {
    Player player = event.getEntity();
    if (player.isUsingItem() && !player.isPassenger()) {
      ItemStack using = player.getUseItem();
      // start with the attribute
      double speed = player.getAttributeValue(net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.wrapAsHolder(TinkerAttributes.USE_ITEM_SPEED.get()));
      // start by calculating tool stat, not an attribute to ensure both hands get their say
      if (using.is(TinkerTags.Items.HELD)) {
        ToolStack tool = ToolStack.from(using);
        speed += tool.getStats().get(ToolStats.USE_ITEM_SPEED) - ToolStats.USE_ITEM_SPEED.getDefaultValue();
      }
      // next, add in deprecated key bonus
      speed = Mth.clamp(speed + ArmorStatModule.getStat(player, TinkerDataKeys.USE_ITEM_SPEED), 0, 1);
      float vanilla = using.getOrDefault(DataComponents.USE_EFFECTS, UseEffects.DEFAULT).speedMultiplier();
      if (vanilla > 0) {
        ClientInput input = event.getInput();
        input.moveVector = input.moveVector.scale((float) (speed / vanilla));
      }
    }
  }

  /** Item tint of the modifier crystal: the color of the modifier ({@code "type": "tconstruct3:modifier_crystal"}) */
  public record ModifierCrystalTint() implements ItemTintSource {
    public static final MapCodec<ModifierCrystalTint> MAP_CODEC = MapCodec.unit(new ModifierCrystalTint());

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
      ModifierId modifier = ModifierCrystalItem.getModifier(stack);
      if (modifier != null) {
        return ARGB.opaque(ResourceColorManager.getColor(Util.makeTranslationKey("modifier", modifier.location())));
      }
      return -1;
    }

    @Override
    public MapCodec<ModifierCrystalTint> type() {
      return MAP_CODEC;
    }
  }
}
