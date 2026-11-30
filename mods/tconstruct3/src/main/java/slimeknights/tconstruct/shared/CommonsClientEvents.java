package slimeknights.tconstruct.shared;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ExtractBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.shared.client.FluidParticle;

/**
 * Client events of the shared module. Teil 27g: fluid particles; Teil 27k: the books and their fonts; the
 * {@code gui} model loader with the library ({@code LibraryClientEvents}).
 * Teil 27g2: the see-through block overlay of soul glass (was {@code TinkerClient#renderBlockOverlay}).
 */
public final class CommonsClientEvents {
  private CommonsClientEvents() {}

  public static void init(IEventBus modBus) {
    // Teil 27k: the books (1.20.1 TinkerClient#onConstruct, fonts in clientSetup)
    slimeknights.tconstruct.library.client.book.TinkerBook.initBook();
    slimeknights.tconstruct.shared.item.TinkerBookItem.books = slimeknights.tconstruct.library.client.book.TinkerBook::getBook;
    modBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, event -> event.enqueueWork(() -> {
      net.minecraft.client.gui.Font unicode = slimeknights.mantle.client.screen.book.BookScreen.newUniformFont();
      for (slimeknights.mantle.client.book.data.BookData book : new slimeknights.mantle.client.book.data.BookData[] {
        slimeknights.tconstruct.library.client.book.TinkerBook.MATERIALS_AND_YOU, slimeknights.tconstruct.library.client.book.TinkerBook.TINKERS_GADGETRY,
        slimeknights.tconstruct.library.client.book.TinkerBook.PUNY_SMELTING, slimeknights.tconstruct.library.client.book.TinkerBook.MIGHTY_SMELTING,
        slimeknights.tconstruct.library.client.book.TinkerBook.FANTASTIC_FOUNDRY, slimeknights.tconstruct.library.client.book.TinkerBook.ENCYCLOPEDIA}) {
        book.fontRenderer = unicode;
      }
    }));
    modBus.addListener(RegisterParticleProvidersEvent.class, event -> event.registerSpecial(TinkerCommons.fluidParticle.get(), new FluidParticle.Factory()));
    NeoForge.EVENT_BUS.addListener(ExtractBlockScreenEffectEvent.class, CommonsClientEvents::extractBlockOverlay);
  }

  /**
   * Blocks in {@link TinkerTags.Blocks#TRANSPARENT_OVERLAY} (soul glass) draw their texture in the light of the
   * player's eyes instead of the dark vanilla overlay, and only while the eyes are really inside the (non-full) shape.
   */
  private static void extractBlockOverlay(ExtractBlockScreenEffectEvent event) {
    if (event.getOverlayType() != ExtractBlockScreenEffectEvent.OverlayType.BLOCK) {
      return;
    }
    BlockState state = event.getState();
    if (!state.is(TinkerTags.Blocks.TRANSPARENT_OVERLAY)) {
      return;
    }
    LocalPlayer player = event.getPlayer();
    BlockPos pos = event.getPos();
    float width = player.getBbWidth() * 0.8F;
    // check collision of the block again, for non-full blocks
    if (!Shapes.joinIsNotEmpty(state.getShape(player.level(), pos).move(pos.getX(), pos.getY(), pos.getZ()),
                               Shapes.create(AABB.ofSize(player.getEyePosition(), width, 1.0E-6D, width)), BooleanOp.AND)) {
      event.setCanceled(true);
      return;
    }
    TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
    BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
    float brightness = Lightmap.getBrightness(player.level().dimensionType(), player.level().getMaxLocalRawBrightness(eyes));
    int color = ARGB.colorFromFloat(1.0f, brightness, brightness, brightness);
    float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
    event.setCustomRenderer((playerState, cameraState, collector, poseStack, sprites, partialTick, hideGui) -> {
      collector.submitCustomGeometry(poseStack, RenderTypes.blockScreenEffect(sprite.atlasLocation()), (pose, builder) -> {
        Matrix4f matrix = pose.pose();
        builder.addVertex(matrix, -1, -1, -0.5f).setUv(u1, v1).setColor(color);
        builder.addVertex(matrix, 1, -1, -0.5f).setUv(u0, v1).setColor(color);
        builder.addVertex(matrix, 1, 1, -0.5f).setUv(u0, v0).setColor(color);
        builder.addVertex(matrix, -1, 1, -0.5f).setUv(u1, v0).setColor(color);
      });
      return true;
    });
  }
}
