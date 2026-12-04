package projectzulu.client;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import projectzulu.ZuluWorld;
import projectzulu.client.world.LimitedMobSpawnerRenderer;
import projectzulu.client.world.LimitedMobSpawnerScreen;
import projectzulu.network.world.OpenLimitedMobSpawnerPayload;
import projectzulu.world.LimitedMobSpawnerBlockEntity;

/** Teil 11 – client registration of batch World: the mob turning inside the limited mob spawner, its editor (T8b). */
public final class WorldClient {
    private WorldClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ZuluWorld.LIMITED_MOB_SPAWNER_ENTITY.get(), LimitedMobSpawnerRenderer::new));
        modBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(OpenLimitedMobSpawnerPayload.TYPE, WorldClient::openEditor));
    }

    private static void openEditor(OpenLimitedMobSpawnerPayload payload, IPayloadContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getBlockEntity(payload.pos()) instanceof LimitedMobSpawnerBlockEntity spawner) {
            minecraft.gui.setScreen(new LimitedMobSpawnerScreen(spawner, spawner.saveCustomOnly(minecraft.level.registryAccess())));
        }
    }
}
