package slimeknights.tconstruct.tools.client.material;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.FishingHook;
import org.jspecify.annotations.Nullable;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.TintedArmorTexture;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.utils.SimpleCache;
import slimeknights.tconstruct.tools.entity.CombatFishingHook;

import java.util.Optional;

/**
 * Renderer for {@link CombatFishingHook}. Mostly a recreation of {@link FishingHookRenderer}, with the bobber textured
 * by the material of the rod. Port 26.3: extends the vanilla renderer to reuse its line origin computation.
 */
public class CombatFishingHookRenderer extends FishingHookRenderer {
  /** Texture under the local folder */
  private static final Identifier LOCAL = TConstruct.getResource("fishing_hook/material");
  /** Easier to append material variants without root */
  private static final Identifier BASE = ArmorTextureSupplier.getTexturePath(LOCAL);

  /** Checks if the given texture is valid */
  @Nullable
  private static Identifier tryTexture(String material) {
    Identifier texture = LOCAL.withSuffix(material);
    if (ArmorTextureSupplier.TEXTURE_VALIDATOR.test(texture)) {
      return ArmorTextureSupplier.getTexturePath(texture);
    }
    return null;
  }

  /** Cache of texture and color for each material. */
  private static final SimpleCache<MaterialVariantId,MaterialTexture> TEXTURE_CACHE = new SimpleCache<>(material -> {
    if (!MaterialId.UNKNOWN.equals(material)) {
      Optional<MaterialRenderInfo> infoOptional = MaterialRenderInfoLoader.INSTANCE.getRenderInfo(material);
      int color = -1;
      int luminosity = 0;
      if (infoOptional.isPresent()) {
        MaterialRenderInfo info = infoOptional.get();
        // first try untinted
        Identifier untinted = info.texture();
        luminosity = info.luminosity();
        if (untinted != null) {
          Identifier texture = tryTexture('_' + untinted.getNamespace() + '_' + untinted.getPath());
          if (texture != null) {
            return new MaterialTexture(texture, -1, luminosity);
          }
        }
        // fallback to tinted
        color = info.vertexColor();
        for (String fallback : info.fallbacks()) {
          Identifier texture = tryTexture('_' + fallback);
          if (texture != null) {
            return new MaterialTexture(texture, color, luminosity);
          }
        }
      }
      // tint base texture
      return new MaterialTexture(BASE, color, luminosity);
    }
    return MaterialTexture.EMPTY;
  });

  public CombatFishingHookRenderer(Context context) {
    super(context);
  }

  /** Clears any cache in the renderer. */
  public static void clearCache() {
    TEXTURE_CACHE.clear();
  }

  /** Render state with the bobber texture */
  public static class State extends FishingHookRenderState {
    public MaterialTexture texture = MaterialTexture.EMPTY;
  }

  @Override
  public FishingHookRenderState createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(FishingHook entity, FishingHookRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    if (state instanceof State hookState && entity instanceof CombatFishingHook hook) {
      hookState.texture = TEXTURE_CACHE.apply(hook.getMaterial());
    }
  }

  @Override
  public void submit(FishingHookRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
    MaterialTexture texture = state instanceof State hookState ? hookState.texture : MaterialTexture.EMPTY;
    poseStack.pushPose();
    poseStack.pushPose();
    poseStack.scale(0.5F, 0.5F, 0.5F);
    poseStack.rotate(camera.orientation);
    int bobberLight = texture.applyLuminosity(state.lightCoords);
    collector.submitCustomGeometry(poseStack, texture.renderType, (pose, buffer) -> {
      texture.vertex(buffer, pose, bobberLight, 0f, 0, 0, 1);
      texture.vertex(buffer, pose, bobberLight, 1f, 0, 1, 1);
      texture.vertex(buffer, pose, bobberLight, 1f, 1, 1, 0);
      texture.vertex(buffer, pose, bobberLight, 0f, 1, 0, 0);
    });
    poseStack.popPose();
    // render the string
    float xa = (float)state.lineOriginOffset.x;
    float ya = (float)state.lineOriginOffset.y;
    float za = (float)state.lineOriginOffset.z;
    float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
      for (int i = 0; i < 16; i++) {
        float a0 = i / 16f;
        float a1 = (i + 1) / 16f;
        stringVertex(xa, ya, za, buffer, pose, a0, a1, width);
        stringVertex(xa, ya, za, buffer, pose, a1, a0, width);
      }
    });
    poseStack.popPose();
    // EntityRenderer#submit without the vanilla bobber of FishingHookRenderer#submit
    if (state.leashStates != null) {
      for (var leashState : state.leashStates) {
        collector.submitLeash(poseStack, leashState);
      }
    }
    this.submitNameDisplay(state, poseStack, collector, camera);
  }

  /** Copy of the private vanilla string vertex */
  private static void stringVertex(float xa, float ya, float za, VertexConsumer buffer, Pose pose, float aa, float nexta, float width) {
    float x = xa * aa;
    float y = ya * (aa * aa + aa) * 0.5F + 0.25F;
    float z = za * aa;
    float nx = xa * nexta - x;
    float ny = ya * (nexta * nexta + nexta) * 0.5F + 0.25F - y;
    float nz = za * nexta - z;
    float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
    nx /= length;
    ny /= length;
    nz /= length;
    buffer.addVertex(pose, x, y, z).setColor(0xFF000000).setNormal(pose, nx, ny, nz).setLineWidth(width);
  }

  /** Texture, color and luminosity of a bobber material */
  public record MaterialTexture(RenderType renderType, int luminosity, int color) {
    public static final MaterialTexture EMPTY = new MaterialTexture(BASE, -1, 0);

    public MaterialTexture(Identifier texture, int color, int luminosity) {
      this(RenderTypes.entityCutoutCull(texture), luminosity, color);
    }

    /** Applies luminosity to the given lightmap color */
    public int applyLuminosity(int packedLight) {
      if (luminosity > 0) {
        return TintedArmorTexture.applyLuminosity(packedLight, luminosity);
      }
      return packedLight;
    }

    /** Draws a vertex using this texture. */
    public void vertex(VertexConsumer consumer, Pose pose, int lightmap, float x, int y, int u, int v) {
      consumer.addVertex(pose, x - 0.5f, y - 0.5f, 0f)
        .setColor(color)
        .setUv(u, v)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(lightmap)
        .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
  }
}
