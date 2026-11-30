package slimeknights.tconstruct.gadgets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jspecify.annotations.Nullable;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity;
import slimeknights.tconstruct.gadgets.entity.FrameType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Renderer of the Tinkers item frames.
 * <p>Port (Teil 27j): the frame models are standalone models ({@link #registerModels}); the orientation, item and map
 * follow the 26.3 {@code ItemFrameRenderer}, the rotation timer of the diamond, manyullyn and netherite frames
 * rotates in 16 steps, the manyullyn frame renders its content full bright and the clear frame hides when filled.
 */
public class FancyItemFrameRenderer<T extends FancyItemFrameEntity> extends EntityRenderer<T, FancyItemFrameRenderer.State> {
  private static final Map<FrameType, StandaloneModelKey<BlockStateModelPart>> MODELS = new EnumMap<>(FrameType.class);
  private static final Map<FrameType, StandaloneModelKey<BlockStateModelPart>> MAP_MODELS = new EnumMap<>(FrameType.class);
  static {
    for (FrameType type : FrameType.values()) {
      String name = "block/frame/" + (type == FrameType.REVERSED_GOLD ? FrameType.GOLD.getSerializedName() : type.getSerializedName());
      MODELS.put(type, key(name));
      MAP_MODELS.put(type, key(name + "_map"));
    }
  }

  private static StandaloneModelKey<BlockStateModelPart> key(String name) {
    String id = TConstruct.getResource(name).toString();
    return new StandaloneModelKey<>(() -> id);
  }

  /** Registers the frame models */
  public static void registerModels(ModelEvent.RegisterStandalone event) {
    for (FrameType type : FrameType.values()) {
      String name = "block/frame/" + (type == FrameType.REVERSED_GOLD ? FrameType.GOLD.getSerializedName() : type.getSerializedName());
      event.register(MODELS.get(type), SimpleUnbakedStandaloneModel.simpleModelWrapper(TConstruct.getResource(name)));
      event.register(MAP_MODELS.get(type), SimpleUnbakedStandaloneModel.simpleModelWrapper(TConstruct.getResource(name + "_map")));
    }
  }

  private final ItemModelResolver itemModelResolver;
  private final MapRenderer mapRenderer;

  public FancyItemFrameRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.itemModelResolver = context.getItemModelResolver();
    this.mapRenderer = context.getMapRenderer();
  }

  @Override
  protected int getBlockLightLevel(T frame, BlockPos pos) {
    int baseLight = super.getBlockLightLevel(frame, pos);
    return frame.getFrameType() == FrameType.MANYULLYN ? Math.max(7, baseLight) : baseLight;
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(T frame, State state, float partialTicks) {
    super.extractRenderState(frame, state, partialTicks);
    FrameType frameType = frame.getFrameType();
    state.frameType = frameType;
    state.direction = frame.getDirection();
    ItemStack stack = frame.getItem();
    this.itemModelResolver.updateForNonLiving(state.item, stack, ItemDisplayContext.FIXED, frame);
    state.rotation = frame.getRotation();
    state.mapId = null;
    if (!stack.isEmpty()) {
      MapId mapId = frame.getFramedMapId(stack);
      if (mapId != null) {
        MapItemSavedData mapData = frame.level().getMapData(mapId);
        if (mapData != null) {
          this.mapRenderer.extractRenderState(mapId, mapData, state.mapRenderState);
          state.mapId = mapId;
        }
      }
    }
    // clear does not render the frame if filled
    state.frame = null;
    if (!state.isInvisible && (frameType != FrameType.CLEAR || stack.isEmpty())) {
      state.frame = Minecraft.getInstance().getModelManager().getStandaloneModel((state.mapId != null ? MAP_MODELS : MODELS).get(frameType));
    }
  }

  @Override
  public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
    super.submit(state, poseStack, collector, camera);
    poseStack.pushPose();
    Direction direction = state.direction;
    Vec3 renderOffset = this.getRenderOffset(state);
    poseStack.translate(-renderOffset.x(), -renderOffset.y(), -renderOffset.z());
    poseStack.translate(direction.getStepX() * 0.46875, direction.getStepY() * 0.46875, direction.getStepZ() * 0.46875);
    float xRot;
    float yRot;
    if (direction.getAxis().isHorizontal()) {
      xRot = 0.0F;
      yRot = 180.0F - direction.toYRot();
    } else {
      xRot = -90 * direction.getAxisDirection().getStep();
      yRot = 180.0F;
    }
    poseStack.rotateDegrees(Axis.XP, xRot);
    poseStack.rotateDegrees(Axis.YP, yRot);

    // frame
    if (state.frame != null) {
      poseStack.pushPose();
      poseStack.translate(-0.5F, -0.5F, -0.5F);
      collector.submitBlockModel(poseStack, Sheets.cutoutBlockItemSheet(), List.of(state.frame), BlockModelRenderState.EMPTY_TINTS, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
      poseStack.popPose();
    }

    // item
    boolean fullbright = state.frameType == FrameType.MANYULLYN;
    poseStack.translate(0.0F, 0.0F, 0.4375F);
    if (state.mapId != null) {
      // 1.20.1 rotated maps by two more steps, 26.3 vanilla by 180 degrees: the same
      poseStack.rotateDegrees(Axis.ZP, (state.rotation + 2) % 4 * 90f);
      poseStack.scale(0.0078125F, 0.0078125F, 0.0078125F);
      poseStack.translate(-64.0F, -64.0F, -1.0F);
      this.mapRenderer.render(state.mapRenderState, poseStack, collector, true, fullbright ? 0x00F000F0 : state.lightCoords);
    } else if (!state.item.isEmpty()) {
      // diamond and co. rotate in 16 steps
      poseStack.rotateDegrees(Axis.ZP, state.rotation * 360f / (state.frameType.hasMoreRotations() ? 16f : 8f));
      float scale = state.frameType == FrameType.CLEAR ? 0.75f : 0.5f;
      poseStack.scale(scale, scale, scale);
      state.item.submit(poseStack, collector, fullbright ? 0x00F000F0 : state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
    poseStack.popPose();
  }

  @Override
  public Vec3 getRenderOffset(State state) {
    return new Vec3(state.direction.getStepX() * 0.3F, -0.25, state.direction.getStepZ() * 0.3F);
  }

  @Override
  protected boolean shouldShowName(T entity, double distanceToCameraSq) {
    return !Minecraft.getInstance().gui.hud.isHidden() && this.entityRenderDispatcher.crosshairPickEntity == entity && entity.getItem().getCustomName() != null;
  }

  @Override
  protected Component getNameTag(T entity) {
    return entity.getItem().getHoverName();
  }

  /** Render state of the fancy frames */
  public static class State extends ItemFrameRenderState {
    public FrameType frameType = FrameType.GOLD;
    @Nullable
    public BlockStateModelPart frame;
  }
}
