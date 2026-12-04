package hexxit.worldgen152;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Which world type the loaded world has: Hexxit Legacy (the overworld runs the 1.5.2 generator,
 * {@link OldChunkGenerator}) or another one (Hexxit Integrated, vanilla presets). Mods with content that belongs to
 * only one of them ask here (Teil 27: Tinkers' Construct 1.4.3 only in Legacy, 3.12.1 only in Integrated); data
 * uses the load condition {@link WorldTypeCondition} instead.
 *
 * <p>Server side the answer comes from the overworld's generator. The server tells every client on login
 * ({@link Payload}); until then, and after leaving a world, {@link #clientLegacy()} is {@code true} (Hexxit Legacy is
 * the pack's world type). Client code that caches something per world type (creative tabs, JEI) registers a
 * listener with {@link #onClientChange}.
 */
public final class HexxitWorldType {
    private HexxitWorldType() {
    }

    private static volatile boolean clientLegacy = true;
    private static volatile MinecraftServer cachedServer;
    private static volatile boolean cachedLegacy;
    private static final List<Consumer<Boolean>> CLIENT_LISTENERS = new CopyOnWriteArrayList<>();

    /** Hexxit Legacy on this server: the overworld runs the 1.5.2 generator. */
    public static boolean isLegacy(MinecraftServer server) {
        if (server != cachedServer) {
            cachedLegacy = server.overworld().getChunkSource().getGenerator() instanceof OldChunkGenerator;
            cachedServer = server;
        }
        return cachedLegacy;
    }

    /** Hexxit Legacy for the world this level belongs to (client levels: what the server sent). */
    public static boolean isLegacy(Level level) {
        MinecraftServer server = level.getServer();
        return level.isClientSide() || server == null ? clientLegacy : isLegacy(server);
    }

    /** Client side: the world type of the world the player is in (true before the server said anything). */
    public static boolean clientLegacy() {
        return clientLegacy;
    }

    /** Client side: called with the new value whenever the world type known to the client changes. */
    public static void onClientChange(Consumer<Boolean> listener) {
        CLIENT_LISTENERS.add(listener);
    }

    private static final java.util.Map<String, Boolean> EXCLUSIVE = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Teil 27k: everything of this namespace belongs only to Hexxit Legacy ({@code legacy} true) or only to the other
     * world types (false). The client hides its items, fluids and JEI categories in the other world type (creative
     * tabs: {@code client.WorldTypeVisibility}, JEI: {@code compat.WorldTypeJeiPlugin}); {@code /give} still works.
     */
    public static void exclusiveNamespace(String namespace, boolean legacy) {
        EXCLUSIVE.put(namespace, legacy);
    }

    /**
     * T4: Hexxit Legacy for data loaded with these registries (they hold the dimensions while reloadable data such as
     * loot tables loads); false if they have no overworld.
     */
    public static boolean isLegacy(net.minecraft.core.HolderGetter.Provider registries) {
        return registries.lookup(net.minecraft.core.registries.Registries.LEVEL_STEM)
                .flatMap(stems -> stems.get(net.minecraft.world.level.dimension.LevelStem.OVERWORLD))
                .map(holder -> holder.value().generator() instanceof OldChunkGenerator)
                .orElse(false);
    }

    /** Whether content of this namespace is left out in the given world type (see {@link #exclusiveNamespace}). */
    public static boolean excluded(String namespace, boolean legacy) {
        Boolean only = EXCLUSIVE.get(namespace);
        return only != null && only != legacy;
    }

    /** Client side: whether content of this namespace is hidden in the world the player is in. */
    public static boolean hiddenOnClient(String namespace) {
        Boolean legacy = EXCLUSIVE.get(namespace);
        return legacy != null && legacy != clientLegacy;
    }

    /**
     * Client side: whether this stack is hidden – an item of a hidden namespace, or a potion, tipped arrow etc. whose
     * potion belongs to one (Tinkers 3.12.1 registers potions of its own effects).
     */
    public static boolean hiddenOnClient(net.minecraft.world.item.ItemStack stack) {
        if (EXCLUSIVE.isEmpty()) {
            return false;
        }
        if (hiddenOnClient(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
            return true;
        }
        net.minecraft.world.item.alchemy.PotionContents potion = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        return potion != null && potion.potion().flatMap(net.minecraft.core.Holder::unwrapKey)
                .map(key -> hiddenOnClient(key.identifier().getNamespace())).orElse(false);
    }

    /** Internal (payload handler, client logout): sets what the client knows. */
    public static void setClient(boolean legacy) {
        if (legacy != clientLegacy) {
            clientLegacy = legacy;
            CLIENT_LISTENERS.forEach(l -> l.accept(legacy));
        }
    }

    /** Sends the world type in the configuration phase (Teil 27k). */
    private record ConfigurationTask(net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener listener)
            implements net.neoforged.neoforge.network.configuration.ICustomConfigurationTask {
        private static final net.minecraft.server.network.ConfigurationTask.Type TYPE =
                new net.minecraft.server.network.ConfigurationTask.Type(Identifier.fromNamespaceAndPath(WorldGen152.MOD_ID, "world_type"));

        @Override
        public void run(Consumer<CustomPacketPayload> sender) {
            MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null && listener.hasChannel(Payload.TYPE)) {
                sender.accept(new Payload(isLegacy(server)));
            }
            listener.finishCurrentTask(TYPE);
        }

        @Override
        public net.minecraft.server.network.ConfigurationTask.Type type() {
            return TYPE;
        }
    }

    /** Server to client on login: the world type of the server's world. */
    public record Payload(boolean legacy) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(WorldGen152.MOD_ID, "world_type"));
        public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Payload::legacy, Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    static void register(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1").optional()
                .commonToClient(Payload.TYPE, Payload.CODEC, (payload, context) -> setClient(payload.legacy())));
        // Teil 27k: also during the configuration phase, so the client knows the world type before JEI builds its
        // ingredient list from the creative tabs (sent at login only, the Tinkers 3.12.1 items were missing in JEI)
        modBus.addListener(net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent.class,
                event -> event.register(new ConfigurationTask(event.getListener())));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new Payload(isLegacy(player.level().getServer())));
            }
        });
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> cachedServer = null);
    }
}
