package slimeknights.tconstruct.library.client.armor;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.data.listener.IEarlySafeManagerReloadListener;
import slimeknights.mantle.data.listener.JsonReloadListener;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.util.JsonHelper;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.TextureType;
import slimeknights.tconstruct.library.client.armor.MultilayerArmorModel.WingsRenderer;
import slimeknights.tconstruct.tools.client.material.CombatFishingHookRenderer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

/**
 * Loads the armor models ({@code assets/<ns>/tinkering/armor_models/*.json}): a list of texture layers per armor name.
 * <p>Port (Teil 27h2): 1.20.1 hooked the models into items through {@code IClientItemExtensions#getGenericArmorModel}.
 * 26.3 renders armor only through equipment assets, so items register an {@link ArmorModelDispatcher} here
 * ({@link #registerDispatcher}) and {@link TinkerArmorLayer} draws the layers.
 */
public class ArmorModelManager implements IEarlySafeManagerReloadListener {
  /** Folder containing the logic */
  public static final String FOLDER = "tinkering/armor_models";

  /** Object representing parsed models */
  public record ArmorModel(List<ArmorTextureSupplier> layers) {
    /** Empty instace for fallback */
    public static final ArmorModel EMPTY = new ArmorModel(List.of());
    /** Loadable for JSON parsing */
    public static final RecordLoadable<ArmorModel> LOADABLE = RecordLoadable.create(ArmorTextureSupplier.LOADER.list(1).requiredField("layers", ArmorModel::layers), ArmorModel::new);
  }

  /* Instance data */
  public static final ArmorModelManager INSTANCE = new ArmorModelManager();
  /** Map of location to texture suppliers */
  private Map<Identifier,ArmorModel> models = Collections.emptyMap();

  private static final List<ArmorModelDispatcher> DISPATCHERS = new ArrayList<>();
  /** Dispatcher for each armor item */
  private static final Map<Item,ArmorModelDispatcher> ITEM_DISPATCHERS = new HashMap<>();

  /**
   * Initializes this manager, registering it with the resource manager
   * @param event  Event
   */
  public static void init(AddClientReloadListenersEvent event) {
    event.addListener(TConstruct.getResource("armor_models"), INSTANCE);
  }

  private ArmorModelManager() {}

  /** Registers the armor model of an item */
  public static void registerDispatcher(Item item, ArmorModelDispatcher dispatcher) {
    ITEM_DISPATCHERS.put(item, dispatcher);
  }

  /** Gets the armor model dispatcher for the given stack, null if the item has no Tinkers armor model */
  @Nullable
  public static ArmorModelDispatcher getDispatcher(ItemStack stack) {
    return stack.isEmpty() ? null : ITEM_DISPATCHERS.get(stack.getItem());
  }

  @Override
  public void onReloadSafe(ResourceManager manager) {
    long time = System.nanoTime();

    // first, load in all fluid textures, means we are allowed to reference them in fluid texture supplier constructors
    ArmorTextureSupplier.TEXTURE_VALIDATOR.onReloadSafe(manager);
    // reuses armor model logic for simplicity
    CombatFishingHookRenderer.clearCache();

    Map<Identifier,JsonElement> splashList = new HashMap<>();
    JsonReloadListener.scanDirectory(manager, FOLDER, JsonHelper.DEFAULT_GSON, splashList);

    // load all models
    ImmutableMap.Builder<Identifier,ArmorModel> builder = ImmutableMap.builder();
    for (Entry<Identifier,JsonElement> entry : splashList.entrySet()) {
      Identifier key = entry.getKey();
      JsonElement element = entry.getValue();
      try {
        builder.put(key, ArmorModel.LOADABLE.convert(element, key.toString()));
      } catch (JsonSyntaxException e) {
        TConstruct.LOG.error("Failed to load armor model from {}", key, e);
      }
    }

    this.models = builder.build();
    // clear dispatcher model cache
    Set<Identifier> missing = new HashSet<>();
    for (ArmorModelDispatcher dispatcher : DISPATCHERS) {
      dispatcher.model = null;
      Identifier name = dispatcher.getName();
      if (!this.models.containsKey(name)) {
        missing.add(name);
      }
    }
    if (!missing.isEmpty()) {
      TConstruct.LOG.error("Missing armor models used by items: {}", missing);
    }
    TConstruct.LOG.info("Loaded {} armor models in {} ms", models.size(), (System.nanoTime() - time) / 1000000f);
  }

  /** Gets the armor model for the given location. Location typically corresponds to armor material name */
  public ArmorModel getModel(Identifier name) {
    return models.getOrDefault(name, ArmorModel.EMPTY);
  }

  /** Helper to cache armor models in the item */
  public abstract static class ArmorModelDispatcher {
    private ArmorModel model;

    public ArmorModelDispatcher() {
      DISPATCHERS.add(this);
    }

    /** Gets the name of the model to use. */
    protected abstract Identifier getName();

    /** Fetches the model from the cache */
    protected ArmorModel getModel(ItemStack stack) {
      if (model == null) {
        model = ArmorModelManager.INSTANCE.getModel(getName());
        if (model == ArmorModel.EMPTY) {
          TConstruct.LOG.warn("Failed to find armor model {}, will skip rendering {}", getName(), stack);
        }
      }
      return model;
    }

    /**
     * Renders the armor. The context holds the armor model of the slot with the entity render state.
     * @param context  Render context
     * @param stack    Armor stack
     * @param slot     Slot of the armor
     * @param wings    Renders the wings of an elytra chestplate, null if the stack has no wings
     */
    public void render(ArmorRenderContext context, ItemStack stack, EquipmentSlot slot, @Nullable WingsRenderer wings) {
      MultilayerArmorModel.render(context, stack, TextureType.fromSlot(slot), getModel(stack), wings);
    }
  }

  /** Dispatcher using a fixed armor model name */
  public static class Named extends ArmorModelDispatcher {
    private final Identifier name;
    public Named(Identifier name) {
      this.name = name;
    }

    @Override
    protected Identifier getName() {
      return name;
    }
  }
}
