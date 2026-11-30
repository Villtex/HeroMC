package slimeknights.tconstruct.library.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.Nullable;
import slimeknights.tconstruct.shared.TinkerCommons;
import slimeknights.tconstruct.shared.block.SlimeType;

/**
 * Slime particle using the sprite of a slimeball, not part of the tic particle system since it uses vanilla particles.
 * <p>Port (Teil 27j): 26.3 builds the item particle from a sprite resolved by the provider, like the vanilla
 * {@code BreakingItemParticle.SlimeProvider}.
 */
public class SlimeParticle extends BreakingItemParticle {
  public SlimeParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
  }

  /** Provider for a slime particle of the given item */
  public static class Factory extends ItemParticleProvider<SimpleParticleType> {
    private final ItemLike slime;

    public Factory(ItemLike slime) {
      this.slime = slime;
    }

    public Factory(SlimeType type) {
      this(() -> TinkerCommons.slimeball.get(type));
    }

    @Nullable
    @Override
    public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
      return new SlimeParticle(level, x, y, z, getSprite(new ItemStackTemplate(slime.asItem()), level, random));
    }
  }
}
