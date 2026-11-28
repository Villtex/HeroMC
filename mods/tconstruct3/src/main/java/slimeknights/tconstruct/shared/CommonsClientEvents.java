package slimeknights.tconstruct.shared;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import slimeknights.tconstruct.shared.client.FluidParticle;

/**
 * Client events of the shared module. Teil 27g: fluid particles; the book fonts come with the books (27k), the
 * {@code gui} model loader with the tables ({@code TableClientEvents}).
 */
public final class CommonsClientEvents {
  private CommonsClientEvents() {}

  public static void init(IEventBus modBus) {
    modBus.addListener(RegisterParticleProvidersEvent.class, event -> event.registerSpecial(TinkerCommons.fluidParticle.get(), new FluidParticle.Factory()));
  }
}
