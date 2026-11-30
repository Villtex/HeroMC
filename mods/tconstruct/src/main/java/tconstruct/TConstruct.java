package tconstruct;

import hexxit.worldgen152.OldGameIds;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import tconstruct.network.TNetwork;
import tconstruct.tools.TEvents;

/**
 * Tinkers' Construct 1.4.3 (mDiyo) for NeoForge, built in parts (docs/PLAN.md, Teil 25a-25f). Part 25a: the tool core
 * ({@link TItems}: materials, patterns, parts and tools; {@link TBlocks}: tool station, part builder, pattern chest,
 * stencil table, tool forge, crafting station and slabs). The pack configuration (TinkersWorkshop.txt) is built in.
 */
@Mod(TConstruct.MOD_ID)
public final class TConstruct {
    public static final String MOD_ID = "tconstruct";

    public TConstruct(IEventBus modBus) {
        modBus.addListener(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent.class, ItemCapabilities::register);
        // Teil 27k: 1.4.3 only in Hexxit Legacy (creative tabs and JEI hide it elsewhere)
        hexxit.worldgen152.HexxitWorldType.exclusiveNamespace(MOD_ID, true);
        CompatCommand.init();
        TItems.register(modBus);
        TBlocks.register(modBus);
        TSmeltery.register(modBus);
        TWorld.register(modBus);
        TPlayer.register(modBus);
        TDeco.register(modBus);
        TSounds.register(modBus);
        tconstruct.menu.TMenus.register(modBus);
        TNetwork.register(modBus);
        tconstruct.entity.TEntities.register(modBus);
        tconstruct.recipe.TRecipes.register(modBus);
        TEvents.register();
        tconstruct.gen.TCWorldGen.register();
        registerOldIds();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            tconstruct.client.TClient.register(modBus);
        }
    }

    /**
     * Teil 27k: 1.4.3 only works in Hexxit Legacy, Tinkers 3.12.1 ({@code tconstruct3}) owns every other world type.
     * The recipes this mod builds in code (melting, alloys, casting, drying, chisel, part builder, tool station) ask
     * this; the server's world when there is one (also single player), else what the server sent the client.
     */
    public static boolean active() {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null ? hexxit.worldgen152.HexxitWorldType.isLegacy(server) : hexxit.worldgen152.HexxitWorldType.clientLegacy();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    /** The ids of 1.5.2 (TinkersWorkshop.txt, game id = config id + 256) for chests and templates of the world generation. */
    private static void registerOldIds() {
        for (TItems.OldId old : TItems.OLD_IDS) {
            OldGameIds.registerItem(old.id() + 256, old.damage(), BuiltIn.name(old.item()));
        }
        TBlocks.registerOldIds();
        TSmeltery.registerOldIds();
        TWorld.registerOldIds();
        TPlayer.registerOldIds();
        TDeco.registerOldIds();
    }

    /** Registry names without touching the registry (the items are not registered yet in the constructor). */
    static final class BuiltIn {
        static String name(java.util.function.Supplier<? extends net.minecraft.world.item.Item> item) {
            if (item instanceof net.neoforged.neoforge.registries.DeferredHolder<?, ?> holder) {
                return holder.getId().toString();
            }
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.get()).toString();
        }
    }
}
