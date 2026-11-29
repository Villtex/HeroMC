package slimeknights.tconstruct.tools;

import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client events of the tools.
 * <p>Teil 27h: only the entity renderers, so the client never meets an entity without renderer. The projectiles are
 * invisible ({@link NoopRenderer}) until Teil 27h2 ports the tool renderers (thrown tool, shuriken, arrow, fishing hook,
 * fluid spit, crystal shot), the armor models, the tool container screen, key bindings and attack particles from the
 * 1.20.1 ToolClientEvents.
 */
public final class ToolClientEvents {
  private ToolClientEvents() {}

  /** Called by the TConstruct constructor on the client */
  public static void init(IEventBus modBus) {
    modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, ToolClientEvents::registerRenderers);
  }

  private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerEntityRenderer(TinkerTools.indestructibleItem.get(), ItemEntityRenderer::new);
    event.registerEntityRenderer(TinkerTools.crystalshotEntity.get(), NoopRenderer::new);
    event.registerEntityRenderer(TinkerTools.fishingHook.get(), NoopRenderer::new);
    event.registerEntityRenderer(TinkerTools.materialArrow.get(), NoopRenderer::new);
    event.registerEntityRenderer(TinkerTools.thrownShuriken.get(), NoopRenderer::new);
    event.registerEntityRenderer(TinkerTools.thrownTool.get(), NoopRenderer::new);
    event.registerEntityRenderer(TinkerModifiers.fluidSpitEntity.get(), NoopRenderer::new);
    event.registerEntityRenderer(TinkerModifiers.fireball.get(), context -> new ThrownItemRenderer<>(context, 0.75f, true));
  }
}
