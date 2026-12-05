package meteors.client;

import meteors.MeteorsMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FlyTowardsPositionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * EntityMeteorShieldParticleFX: an enchantment-table particle (flies into the shield) drawn from the mod's own
 * particles.png (16 x 16 cells): a coloured dot of the row of the meteor type (one of six sizes; the mixed type picks
 * a row at random), or in one of eight cases one of the yellow runes 6-13 of the first row.
 */
public class ShieldParticle extends FlyTowardsPositionParticle {
    private static final SingleQuadParticle.Layer LAYER = new SingleQuadParticle.Layer(true, MeteorsMod.id("textures/entity/shield_particles.png"),
            RenderPipelines.TRANSLUCENT_PARTICLE, RenderPipelines.OIT_PARTICLE);
    private final int cell;

    ShieldParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites, int row) {
        super(level, x, y, z, xd, yd, zd, false, Particle.LifetimeAlpha.ALWAYS_OPAQUE, sprites.first());
        if (this.random.nextInt(8) != 0) {
            this.cell = (int) (Math.random() * 6.0) + (row < 0 ? (int) (Math.random() * 5.0) : row) * 16;
        } else {
            this.cell = (int) (Math.random() * 8.0 + 6.0);
        }
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return LAYER;
    }

    @Override
    protected float getU0() {
        return (this.cell % 16) / 16.0F;
    }

    @Override
    protected float getU1() {
        return (this.cell % 16 + 1) / 16.0F;
    }

    @Override
    protected float getV0() {
        return (this.cell / 16) / 16.0F;
    }

    @Override
    protected float getV1() {
        return (this.cell / 16 + 1) / 16.0F;
    }

    /** Row 0-4 = meteor type, -1 = mixed (meteor_shield_5). */
    public record Provider(SpriteSet sprites, int row) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                                       RandomSource random) {
            return new ShieldParticle(level, x, y, z, xd, yd, zd, this.sprites, this.row);
        }
    }
}
