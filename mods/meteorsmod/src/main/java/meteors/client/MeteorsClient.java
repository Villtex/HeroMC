package meteors.client;

import meteors.MeteorsMod;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;

/**
 * ClientProxy.registerRenderers: the falling meteor, the alien creeper (creeper model, meteorcreeper.png, always charged)
 * and the comet kitty (cat model with cometKitty.png and the space helmet of ModelCometKitty), the thrown summoner as
 * its item, the shield ray and beam and the timer model ({@link MeteorsRenderers}); the dust and shield particles
 * ({@link ShieldParticle}, from particles.png) and the detector needles.
 */
public final class MeteorsClient {
    private static final Identifier CREEPER = MeteorsMod.id("textures/entity/meteorcreeper.png");
    private static final Identifier KITTY = MeteorsMod.id("textures/entity/comet_kitty.png");

    private MeteorsClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, e -> {
            e.registerEntityRenderer(MeteorsMod.FALLING_METEOR.get(), FallingMeteorRenderer::new);
            e.registerEntityRenderer(MeteorsMod.METEOR_SUMMONER_ENTITY.get(), ThrownItemRenderer::new);
            e.registerEntityRenderer(MeteorsMod.ALIEN_CREEPER.get(), c -> new CreeperRenderer(c) {
                @Override
                public Identifier getTextureLocation(CreeperRenderState state) {
                    return CREEPER;
                }
            });
            e.registerEntityRenderer(MeteorsMod.COMET_KITTY.get(), c -> new CatRenderer(c) {
                {
                    this.addLayer(new MeteorsRenderers.KittyHelmet(this));
                }

                @Override
                public Identifier getTextureLocation(CatRenderState state) {
                    return KITTY;
                }
            });
            e.registerBlockEntityRenderer(MeteorsMod.METEOR_SHIELD_ENTITY.get(), MeteorsRenderers.Shield::new);
            e.registerBlockEntityRenderer(MeteorsMod.METEOR_TIMER_ENTITY.get(), MeteorsRenderers.Timer::new);
        });
        modBus.addListener(RegisterParticleProvidersEvent.class, e -> {
            e.registerSpriteSet(MeteorsMod.METEOR_DUST.get(), s -> new MeteorDustParticle.Provider(s, 0.09F, 0.09F, 0.09F));
            e.registerSpriteSet(MeteorsMod.FREZA_DUST.get(), s -> new MeteorDustParticle.Provider(s, 0.2F, 1.0F, 0.8F));
            for (int i = 0; i < MeteorsMod.SHIELD_PARTICLES.size(); i++) {
                int row = i < 5 ? i : -1;
                e.registerSpriteSet(MeteorsMod.SHIELD_PARTICLES.get(i).get(), s -> new ShieldParticle.Provider(s, row));
            }
        });
        modBus.addListener(RegisterRangeSelectItemModelPropertyEvent.class, e -> e.register(MeteorsMod.id("detector"), DetectorAngle.MAP_CODEC));
    }
}
