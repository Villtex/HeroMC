package slimeknights.tconstruct.tools.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.sources.LazyLoadedImage;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ExtraCodecs;
import org.jspecify.annotations.Nullable;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;

import java.util.Map.Entry;

/**
 * Sprite source creating modifier textures for banners using shield banner textures
 * ({@code "type": "tconstruct3:shield_banner_to_modifier"} in {@code atlases/blocks.json}).
 * <p>Port (Teil 27h2): banner patterns are a data registry in 26.3, so instead of the fixed shield materials the
 * shield pattern textures ({@code textures/entity/shield/<pattern>.png} of every namespace) are searched, as the
 * TODO in the original suggested. The pattern ID is the texture name.
 */
public record ShieldBannerModifierSpriteSource(int cropX, int cropY, int cropWidth, int cropHeight, Identifier destinationPrefix, int offsetX, int offsetY, int outSize) implements SpriteSource {
  public static final Identifier ID = TConstruct.getResource("shield_banner_to_modifier");
  /** Shield pattern textures */
  private static final FileToIdConverter SHIELD_TEXTURES = new FileToIdConverter("textures/entity/shield", ".png");
  private static final Codec<Integer> NON_NEGATIVE = ExtraCodecs.intRange(0, Integer.MAX_VALUE);
  private static final Codec<Integer> SHIELD_SIZE = ExtraCodecs.intRange(0, 64);
  private static final MapCodec<ShieldBannerModifierSpriteSource> FLAT_CODEC = RecordCodecBuilder.<ShieldBannerModifierSpriteSource>mapCodec(inst -> inst.group(
    SHIELD_SIZE.fieldOf("crop_x").forGetter(ShieldBannerModifierSpriteSource::cropX),
    SHIELD_SIZE.fieldOf("crop_y").forGetter(ShieldBannerModifierSpriteSource::cropY),
    SHIELD_SIZE.fieldOf("crop_width").forGetter(ShieldBannerModifierSpriteSource::cropWidth),
    SHIELD_SIZE.fieldOf("crop_height").forGetter(ShieldBannerModifierSpriteSource::cropHeight),
    Identifier.CODEC.fieldOf("destination_prefix").forGetter(ShieldBannerModifierSpriteSource::destinationPrefix),
    NON_NEGATIVE.fieldOf("offset_x").forGetter(ShieldBannerModifierSpriteSource::offsetX),
    NON_NEGATIVE.fieldOf("offset_y").forGetter(ShieldBannerModifierSpriteSource::offsetY),
    NON_NEGATIVE.fieldOf("output_size").forGetter(ShieldBannerModifierSpriteSource::outSize)
  ).apply(inst, ShieldBannerModifierSpriteSource::new)).validate(source -> {
    if (source.cropX + source.cropWidth >= 64 || source.cropY + source.cropHeight >= 64) {
      return DataResult.error(() -> "Invalid banner shield modifier sprite source: crop region must be within 64 by 64");
    } else if (source.offsetX + source.cropWidth >= source.outSize || source.offsetY + source.cropHeight >= source.outSize) {
      return DataResult.error(() -> "Invalid banner shield modifier sprite source: crop result must be placed within output size " + source.outSize);
    }
    return DataResult.success(source);
  });
  /** The 1.20.1 atlas files nest the fields under {@code "value"} (Forge sprite source format), 26.3 has them flat */
  public static final MapCodec<ShieldBannerModifierSpriteSource> CODEC = Codec.mapEither(FLAT_CODEC.codec().fieldOf("value"), FLAT_CODEC)
    .xmap(either -> either.map(l -> l, r -> r), com.mojang.datafixers.util.Either::right);

  @Override
  public void run(ResourceManager manager, Output output) {
    for (Entry<Identifier, Resource> entry : SHIELD_TEXTURES.listMatchingResources(manager).entrySet()) {
      Identifier input = entry.getKey();
      Identifier pattern = SHIELD_TEXTURES.fileToId(input);
      // skip the plain shield texture, not a pattern
      if (pattern.getPath().contains("/") || pattern.getPath().endsWith("_nopattern")) {
        continue;
      }
      LazyLoadedImage image = new LazyLoadedImage(input, entry.getValue(), 1);
      Identifier destination = destinationPrefix.withSuffix(MaterialRenderInfo.getSuffix(pattern));
      output.add(destination, new BannerModifierSpriteSupplier(image, input, destination));
    }
  }

  @Override
  public MapCodec<ShieldBannerModifierSpriteSource> codec() {
    return CODEC;
  }

  /** Generates a cropped sprite lazily */
  private class BannerModifierSpriteSupplier implements DiscardableLoader {
    private final LazyLoadedImage original;
    private final Identifier input, output;

    private BannerModifierSpriteSupplier(LazyLoadedImage original, Identifier input, Identifier output) {
      this.original = original;
      this.input = input;
      this.output = output;
    }

    @Nullable
    @Override
    public SpriteContents get(SpriteResourceLoader loader) {
      try {
        // its possible the original is bigger than we expect due to HD pack, if so scale it accordingly
        // we only support scaling if it is a multiple of width
        NativeImage original = this.original.get();
        int scale = original.getWidth() / 64;
        if (scale == 0) {
          TConstruct.LOG.warn("Unable to crop {} to produce {} as texture size is less than 64", input, output);
        } else {
          NativeImage generated = new NativeImage(outSize * scale, outSize * scale, true);
          original.copyRect(generated, cropX * scale, cropY * scale, offsetX * scale, offsetY * scale, cropWidth * scale, cropHeight * scale, false, false);
          return new SpriteContents(this.output, new FrameSize(generated.getWidth(), generated.getHeight()), generated);
        }
      } catch (Exception ex) {
        TConstruct.LOG.warn("Unable to crop {} to produce {}", this.input, this.output, ex);
      } finally {
        this.original.release();
      }
      return MissingTextureAtlasSprite.create();
    }

    @Override
    public void discard() {
      this.original.release();
    }
  }
}
