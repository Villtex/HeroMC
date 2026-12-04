package slimeknights.mantle.loot;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.registries.NewDatapackRegistryEvent;
import net.neoforged.neoforge.registries.callback.BakeCallback;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.loot.LootTableInjection.LootPoolInjection;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Class handling injecting additional entries into loot tables */
public enum LootTableInjector implements BakeCallback<LootTableInjection> {
  INSTANCE;

  /** Registry key */
  public static final ResourceKey<Registry<LootTableInjection>> REGISTRY_KEY = ResourceKey.createRegistryKey(Mantle.getResource("loot_injectors"));
  /** Datapack folder for the injector */
  public static final String FOLDER = "mantle/loot_injectors";

  /** Initializes the loot table injector */
  public static void init(IEventBus modBus) {
    modBus.addListener(NewDatapackRegistryEvent.class, INSTANCE::addRegistries);
    NeoForge.EVENT_BUS.addListener(LootTableLoadEvent.class, INSTANCE::lootTableLoad);
  }

  /** Map of injections to use on loot table load, per namespace of the injector files */
  private Map<Identifier,Map<String,LootTableInjection>> injections = Collections.emptyMap();

  /**
   * Called to register the injector as a data registry
   * Needed to ensure it loads before loot tables which are a reloadable registry.
   */
  private void addRegistries(NewDatapackRegistryEvent event) {
    // Port: world (not reloadable) registry, so it is loaded before the reloadable loot tables like in 1.20.1
    event.<LootTableInjection>worldRegistry(builder -> builder.key(REGISTRY_KEY).codec(LootTableInjection.CODEC).configurator(registry -> registry.onBake(this)));
  }

  @Override
  public void onBake(Registry<LootTableInjection> registry) {
    long time = System.nanoTime();
    // Port (T4): grouped by the namespace of the file, world registries see no dimensions, so the world type condition
    // (worldgen152:world_type) cannot work here; namespaces of the other world type are skipped when the table loads
    Map<Identifier,Map<String,LootTableInjection.Builder>> builders = new HashMap<>();
    int loaded = 0;
    for (Map.Entry<ResourceKey<LootTableInjection>,LootTableInjection> entry : registry.entrySet()) {
      LootTableInjection injection = entry.getValue();
      LootTableInjection.Builder builder = builders.computeIfAbsent(injection.name(), id -> new HashMap<>())
        .computeIfAbsent(entry.getKey().identifier().getNamespace(), ns -> new LootTableInjection.Builder());
      for (LootPoolInjection pool : injection.pools()) {
        builder.addToPool(pool);
      }
      loaded++;
    }
    // build final map
    Map<Identifier,Map<String,LootTableInjection>> built = new HashMap<>();
    builders.forEach((table, byNamespace) -> {
      Map<String,LootTableInjection> map = new HashMap<>();
      byNamespace.forEach((ns, builder) -> map.put(ns, builder.build(table)));
      built.put(table, Map.copyOf(map));
    });
    injections = Map.copyOf(built);
    // log timer
    Mantle.logger.info("Loaded {} loot table injectors injecting into {} tables in {} ms", loaded, injections.size(), (System.nanoTime() - time) / 1000000f);
  }

  /** Called on loot table load to handle the actual injection */
  private void lootTableLoad(LootTableLoadEvent event) {
    Map<String,LootTableInjection> byNamespace = injections.get(event.getName());
    if (byNamespace != null) {
      boolean legacy = hexxit.worldgen152.HexxitWorldType.isLegacy(event.getRegistries());
      LootTable table = event.getTable();
      byNamespace.forEach((namespace, injection) -> {
        if (hexxit.worldgen152.HexxitWorldType.excluded(namespace, legacy)) {
          return;
        }
        Mantle.logger.debug("Injecting into {} pools in the table {}", injection.pools().size(), injection.name());
        for (LootPoolInjection pool : injection.pools()) {
          pool.inject(table);
        }
      });
    }
  }
}
