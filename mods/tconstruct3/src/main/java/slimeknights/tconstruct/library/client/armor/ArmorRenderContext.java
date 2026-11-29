package slimeknights.tconstruct.library.client.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.core.RegistryAccess;
import org.jspecify.annotations.Nullable;

/**
 * Port (Teil 27h2): replaces the {@code Model}/{@code MultiBufferSource} pair of the 1.20.1 armor textures. 26.3 renders
 * by submitting the model with its render state, so a texture only says which render type, light and color to use.
 * The model can be switched (armor model, wings model) while rendering one stack.
 */
public final class ArmorRenderContext {
  private final PoseStack poseStack;
  private final SubmitNodeCollector collector;
  private final int outlineColor;
  private final RegistryAccess registryAccess;
  /** Model of the entity, for parts following the head */
  @Nullable
  private HumanoidModel<?> parentModel;
  private Model<Object> model;
  private Object state;
  private int light;
  /** Submit order, so later layers draw over earlier ones */
  private int order = 0;

  @SuppressWarnings("unchecked")
  public <S> ArmorRenderContext(Model<? super S> model, S state, PoseStack poseStack, SubmitNodeCollector collector, int light, int outlineColor, RegistryAccess registryAccess) {
    this.model = (Model<Object>) model;
    this.state = state;
    this.poseStack = poseStack;
    this.collector = collector;
    this.light = light;
    this.outlineColor = outlineColor;
    this.registryAccess = registryAccess;
  }

  /** Changes the model to render, e.g. to the wings */
  @SuppressWarnings("unchecked")
  public <S> void setModel(Model<? super S> model, S state) {
    this.model = (Model<Object>) model;
    this.state = state;
  }

  /** Render state of the entity */
  public Object state() {
    return state;
  }

  /** Model of the entity, null if not a humanoid */
  @Nullable
  public HumanoidModel<?> parentModel() {
    return parentModel;
  }

  public void setParentModel(@Nullable HumanoidModel<?> parentModel) {
    this.parentModel = parentModel;
  }

  public PoseStack poseStack() {
    return poseStack;
  }

  public SubmitNodeCollector collector() {
    return collector;
  }

  /** Packed light of the entity */
  public int light() {
    return light;
  }

  public void setLight(int light) {
    this.light = light;
  }

  public int outlineColor() {
    return outlineColor;
  }

  public RegistryAccess registryAccess() {
    return registryAccess;
  }

  /** Next submit order */
  public int nextOrder() {
    return order++;
  }

  /** Submits the current model with the given render type, light and ARGB tint */
  public void submit(RenderType renderType, int light, int color) {
    submit(renderType, light, color, null);
  }

  /** Submits the current model with the given render type, light, ARGB tint and sprite mapping (trims) */
  public void submit(RenderType renderType, int light, int color, @Nullable UvMapping sprite) {
    collector.order(nextOrder()).submitModel(model, state, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, color, sprite, outlineColor);
  }
}
