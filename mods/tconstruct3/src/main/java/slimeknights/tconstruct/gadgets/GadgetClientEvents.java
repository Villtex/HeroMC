package slimeknights.tconstruct.gadgets;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import slimeknights.tconstruct.gadgets.client.FancyArmorStandRenderer;
import slimeknights.tconstruct.gadgets.client.FancyItemFrameRenderer;
import slimeknights.tconstruct.gadgets.entity.shuriken.ShurikenEntityBase;
import slimeknights.tconstruct.tools.client.material.ThrownShurikenRenderer;

/** Client events of the gadgets. Port (Teil 27j): listeners are added in {@link #init}. */
public final class GadgetClientEvents {
  private GadgetClientEvents() {}

  /** Called by the TConstruct constructor on the client */
  public static void init(IEventBus modBus) {
    modBus.addListener(ModelEvent.RegisterStandalone.class, FancyItemFrameRenderer::registerModels);
    modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, GadgetClientEvents::registerRenderers);
    modBus.addListener(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent.class,
                       event -> event.registerMobEffect(new slimeknights.tconstruct.gadgets.client.CarryEffectClientExtension(), TinkerGadgets.carryEffect.get()));
  }

  private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerEntityRenderer(TinkerGadgets.itemFrameEntity.get(), FancyItemFrameRenderer::new);
    event.registerEntityRenderer(TinkerGadgets.armorStandEntity.get(), FancyArmorStandRenderer::new);
    EntityRendererProvider<ThrowableItemProjectile> throwable = ThrownItemRenderer::new;
    event.registerEntityRenderer(TinkerGadgets.glowBallEntity.get(), throwable);
    event.registerEntityRenderer(TinkerGadgets.eflnEntity.get(), throwable);
    EntityRendererProvider<ShurikenEntityBase> shuriken = ThrownShurikenRenderer::new;
    event.registerEntityRenderer(TinkerGadgets.quartzShurikenEntity.get(), shuriken);
    event.registerEntityRenderer(TinkerGadgets.flintShurikenEntity.get(), shuriken);
  }
}
