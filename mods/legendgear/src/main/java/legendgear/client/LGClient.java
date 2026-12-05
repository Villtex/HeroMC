package legendgear.client;

import legendgear.LGBlocks;
import legendgear.LGConfig;
import legendgear.LGEntities;
import legendgear.LGItems;
import legendgear.LegendGear;
import legendgear.item.MagicMirrorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.common.NeoForge;
import legendgear.LGParticles;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * ClientProxy.registerRenderers: the thrown medallions and the boomerang as their item, the effect entities draw
 * nothing; bomb, ender bomb, starbeam star, hookshot and (PrismaticXP) the experience orbs have their own renderers
 * ({@link LGEntityRenderers}), so have pedestal, skybeam and starstone. The particles of the proxy are
 * {@link LGParticle}. Also the portal swirl of the magic mirror and of the ender augment's recall (timeInPortal).
 */
public final class LGClient {
    private LGClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterParticleProvidersEvent.class, e -> {
            e.registerSpriteSet(LGParticles.RUNE.get(), LGParticle.Provider::new);
            e.registerSpriteSet(LGParticles.SCRAMBLE.get(), LGParticle.Provider::new);
            e.registerSpriteSet(LGParticles.FLARE.get(), LGParticle.Provider::new);
            e.registerSpriteSet(LGParticles.SPARKLE.get(), LGParticle.Provider::new);
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, e -> {
            e.registerEntityRenderer(LGEntities.MEDALLION.get(), ThrownItemRenderer::new);
            e.registerEntityRenderer(LGEntities.MAGIC_BOOMERANG.get(), ThrownItemRenderer::new);
            e.registerEntityRenderer(LGEntities.HOOKSHOT_HOOK.get(), LGEntityRenderers.Hookshot::new);
            e.registerEntityRenderer(LGEntities.BOMB.get(), LGEntityRenderers.Bomb::new);
            e.registerEntityRenderer(LGEntities.QUAKE.get(), NoopRenderer::new);
            e.registerEntityRenderer(LGEntities.ARROW_STORM.get(), NoopRenderer::new);
            e.registerEntityRenderer(LGEntities.FIREBLAST.get(), NoopRenderer::new);
            e.registerEntityRenderer(LGEntities.BOMB_BLAST.get(), NoopRenderer::new);
            e.registerEntityRenderer(LGEntities.WHIRLWIND.get(), NoopRenderer::new);
            e.registerEntityRenderer(LGEntities.GRIND_STAR.get(), LGEntityRenderers.GrindStar::new);
            e.registerEntityRenderer(LGEntities.FALLING_STAR.get(), FallingStarRenderer::new);
            e.registerEntityRenderer(LGEntities.ENDER_BOMB.get(), LGEntityRenderers.EnderBomb::new);
            if (LGConfig.PRISMATIC_XP) {
                e.registerEntityRenderer(EntityTypes.EXPERIENCE_ORB, LGEntityRenderers.PrismaticXp::new);
            }
            e.registerBlockEntityRenderer(LGBlocks.PEDESTAL_ENTITY.get(), PedestalRenderer::new);
            e.registerBlockEntityRenderer(LGBlocks.SKYBEAM_ENTITY.get(), SkybeamRenderer::new);
            e.registerBlockEntityRenderer(LGBlocks.STARSTONE_ENTITY.get(), StarstoneRenderer::new);
        });
        modBus.addListener(RegisterRenderPipelinesEvent.class, LGRenderTypes::registerPipelines);
        modBus.addListener(RegisterRangeSelectItemModelPropertyEvent.class, e -> e.register(LegendGear.id("ammo_digit"), AmmoDigit.CODEC));
        modBus.addListener(RegisterColorHandlersEvent.ItemTintSources.class, e -> e.register(LegendGear.id("ammo_digit"), AmmoDigit.CODEC));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> portalSwirl());
    }

    private static boolean recalling;

    /**
     * MagicMirror.onUsingItemTick: timeInPortal = max(progress * 0.95, timeInPortal) while the mirror is held up;
     * AugmentedSwordHandler: timeInPortal = 0.005 * recallTime while the ender recall waits, 0 when it fires.
     */
    private static void portalSwirl() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            recalling = false;
            return;
        }
        if (player.isUsingItem() && player.getUseItem().is(LGItems.MAGIC_MIRROR.get())) {
            float progress = (MagicMirrorItem.USE_TIME - player.getUseItemRemainingTicks()) * 1.0F / MagicMirrorItem.USE_TIME;
            player.portalEffectIntensity = Math.max(progress * 0.95F, player.portalEffectIntensity);
        }
        int recall = player.getPersistentData().getIntOr("recallTime", 0);
        if (recall > 0) {
            player.portalEffectIntensity = 0.005F * recall;
        } else if (recalling) {
            player.portalEffectIntensity = 0.0F;
        }
        recalling = recall > 0;
    }
}
