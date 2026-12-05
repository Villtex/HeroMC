package slimeknights.tconstruct.library.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import com.mojang.math.Transformation;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.fluids.FluidStack;
import slimeknights.mantle.client.model.util.MantleItemLayerModel;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.util.ItemLayerPixels;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Function;

/**
 * Port (Teil 27f2): sprite lookup for the Tinkers item models.
 * In 1.20.1 the models fetched sprites with a {@code Function<Material,TextureAtlasSprite>} while baking, which also
 * requested them for the block atlas. In 26.3 every texture under {@code textures/item} is on the item atlas already
 * (directory source), and the dynamic models resolve sprites lazily when a stack is first drawn. This getter looks a
 * texture up on the item atlas, then the block atlas (fluids, block textures), without logging missing ones.
 */
public final class TinkerSprites {
  /** Sprite getter for the model code */
  public static final Function<Material, TextureAtlasSprite> GETTER = TinkerSprites::get;

  private TinkerSprites() {}

  /** Finds the sprite on the item or block atlas, null if missing */
  @Nullable
  public static TextureAtlasSprite find(Identifier texture) {
    if (MissingTextureAtlasSprite.getLocation().equals(texture)) {
      return null;
    }
    var manager = Minecraft.getInstance().getAtlasManager();
    for (Identifier atlasId : new Identifier[] { AtlasIds.ITEMS, AtlasIds.BLOCKS }) {
      TextureAtlas atlas = manager.getAtlasOrThrow(atlasId);
      TextureAtlasSprite sprite = atlas.getSprite(texture);
      if (sprite != atlas.missingSprite()) {
        return sprite;
      }
    }
    return null;
  }

  /** Gets the sprite for the material, or the missing sprite of the item atlas */
  public static TextureAtlasSprite get(Material material) {
    TextureAtlasSprite sprite = find(material.sprite());
    return sprite != null ? sprite : missing();
  }

  /** Gets the sprite for the texture, or the missing sprite of the item atlas */
  public static TextureAtlasSprite get(Identifier texture) {
    TextureAtlasSprite sprite = find(texture);
    return sprite != null ? sprite : missing();
  }

  /** Checks if the material exists on one of the atlases */
  public static boolean exists(Material material) {
    return find(material.sprite()) != null;
  }

  /** Missing sprite of the item atlas */
  public static TextureAtlasSprite missing() {
    return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).missingSprite();
  }

  /**
   * Swaps the sprite of the quad, keeping the relative UVs. Unlike Mantle's {@code QuadRetexture.swapSprite} this picks
   * the item render type for the atlas of the new sprite (fluid sprites are on the block atlas, part sprites on the item atlas).
   */
  public static BakedQuad swapSprite(BakedQuad quad, TextureAtlasSprite sprite) {
    TextureAtlasSprite old = quad.materialInfo().sprite();
    if (old == sprite) {
      return quad;
    }
    float oldU = old.getU1() - old.getU0(), oldV = old.getV1() - old.getV0();
    long[] uvs = new long[4];
    for (int i = 0; i < 4; i++) {
      long packed = quad.packedUV(i);
      float u = (UVPair.unpackU(packed) - old.getU0()) / oldU;
      float v = (UVPair.unpackV(packed) - old.getV0()) / oldV;
      uvs[i] = UVPair.pack(sprite.getU(u), sprite.getV(v));
    }
    BakedQuad.MaterialInfo info = quad.materialInfo();
    BakedQuad.MaterialInfo swapped = BakedQuad.MaterialInfo.of(new Material.Baked(sprite, false), sprite.transparency(),
      info.tintIndex(), info.shadeDirectionOverride(), info.lightEmission(), info.ambientOcclusion());
    return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), uvs[0], uvs[1], uvs[2], uvs[3],
      quad.direction(), swapped, quad.bakedNormals(), quad.bakedColors());
  }

  /** Makes fluids a bit thicker than the mask (scaled around the item center), 1.20.1 {@code FluidContainerModel.FLUID_TRANSFORM} */
  public static final Transformation FLUID_TRANSFORM = new Transformation(
    new org.joml.Matrix4f().translate(0, 0, 0.5f).scale(1, 1, 1.002f).translate(0, 0, -0.5f));

  /**
   * Builds the quads of a fluid in the shape of a mask sprite, replacing the 1.20.1 {@code UnbakedGeometryHelper} item
   * mask (that needs a model baker in 26.3). Used by fluid modifier models and the fluid container model.
   * @param fluid      Fluid to draw, color, light and still texture come from Mantle's fluid models
   * @param mask       Sprite whose opaque pixels make the shape
   * @param transform  Transformation for the quads
   * @param pixels     Pixels to prevent z-fighting, or null
   */
  public static List<BakedQuad> fluidQuads(FluidStack fluid, TextureAtlasSprite mask, Transformation transform, @Nullable ItemLayerPixels pixels) {
    TextureAtlasSprite still = FluidRenderer.getStillSprite(fluid);
    int color = FluidRenderer.getColor(fluid);
    int light = fluid.getFluid().getFluidType().getLightLevel(fluid);
    List<BakedQuad> quads = MantleItemLayerModel.getQuadsForSprite(color, -1, mask, transform.compose(FLUID_TRANSFORM), light, pixels);
    // the front and back of getQuadsForSprite are full faces that the mask cuts out with its alpha; swapped to the fluid
    // (opaque) they would cover the whole item, so give them one small quad per opaque mask pixel (1.20.1 convertTexture)
    List<BakedQuad> shaped = new java.util.ArrayList<>(quads.size());
    for (BakedQuad quad : quads) {
      if (quad.direction() == net.minecraft.core.Direction.NORTH || quad.direction() == net.minecraft.core.Direction.SOUTH) {
        pixelQuads(quad, mask, shaped);
      } else {
        shaped.add(quad);
      }
    }
    return shaped.stream().map(quad -> swapSprite(quad, still)).toList();
  }

  /** Splits a full front/back face of {@code getQuadsForSprite} into one quad per opaque pixel of the mask. */
  private static void pixelQuads(BakedQuad face, TextureAtlasSprite mask, List<BakedQuad> out) {
    boolean front = face.direction() == net.minecraft.core.Direction.SOUTH;
    // front: p0 (0,0), p1 (1,0), p2 (1,1), p3 (0,1); back: p0 (0,0), p1 (0,1), p2 (1,1), p3 (1,0), x = right, y = up
    org.joml.Vector3fc p0 = face.position0();
    org.joml.Vector3fc px = front ? face.position1() : face.position3();
    org.joml.Vector3fc py = front ? face.position3() : face.position1();
    long uv0 = face.packedUV(0), uvx = front ? face.packedUV(1) : face.packedUV(3), uvy = front ? face.packedUV(3) : face.packedUV(1);
    int w = mask.contents().width(), h = mask.contents().height();
    for (int row = 0; row < h; row++) {
      for (int x = 0; x < w; x++) {
        if ((mask.getPixelARGB(0, x, row) >> 24 & 0xFF) / 255f <= 0.1f) {
          continue;
        }
        float s0 = x / (float) w, s1 = (x + 1) / (float) w;
        float t0 = (h - 1 - row) / (float) h, t1 = (h - row) / (float) h;
        float[][] st = front ? new float[][] {{s0, t0}, {s1, t0}, {s1, t1}, {s0, t1}} : new float[][] {{s0, t0}, {s0, t1}, {s1, t1}, {s1, t0}};
        org.joml.Vector3f[] pos = new org.joml.Vector3f[4];
        long[] uvs = new long[4];
        for (int i = 0; i < 4; i++) {
          float s = st[i][0], t = st[i][1];
          pos[i] = new org.joml.Vector3f(p0.x() + s * (px.x() - p0.x()) + t * (py.x() - p0.x()),
            p0.y() + s * (px.y() - p0.y()) + t * (py.y() - p0.y()), p0.z() + s * (px.z() - p0.z()) + t * (py.z() - p0.z()));
          float u = UVPair.unpackU(uv0) + s * (UVPair.unpackU(uvx) - UVPair.unpackU(uv0)) + t * (UVPair.unpackU(uvy) - UVPair.unpackU(uv0));
          float v = UVPair.unpackV(uv0) + s * (UVPair.unpackV(uvx) - UVPair.unpackV(uv0)) + t * (UVPair.unpackV(uvy) - UVPair.unpackV(uv0));
          uvs[i] = UVPair.pack(u, v);
        }
        out.add(new BakedQuad(pos[0], pos[1], pos[2], pos[3], uvs[0], uvs[1], uvs[2], uvs[3], face.direction(), face.materialInfo(), face.bakedNormals(), face.bakedColors()));
      }
    }
  }

  /** Checks if the sprite is a missing sprite */
  public static boolean isMissing(TextureAtlasSprite sprite) {
    return MissingTextureAtlasSprite.getLocation().equals(sprite.contents().name());
  }
}
