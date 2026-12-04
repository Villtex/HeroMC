package slimeknights.mantle.client.book.structure;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import slimeknights.mantle.client.book.structure.level.TemplateLevel;

import javax.annotation.Nullable;
import java.util.Collection;

/**
 * Picture-in-picture state of a book structure, drawn by {@link StructurePictureRenderer}.
 * Port (T6): 26.3 draws 3D content in a GUI only through picture-in-picture renderers. All fields are values (the
 * rotation is a copy), so two equal states mean the texture of the last frame can be blitted again.
 * @param level      Blocks of the structure
 * @param positions  Positions holding a block, drawn if the level shows them
 * @param limiter    Build animation step, part of the state so the picture updates when it changes
 * @param rotation   Rotation of the structure around its center
 * @param size       Size of the structure in blocks
 * @param scale      Pixels per block at GUI scale 1
 */
public record StructureRenderState(
  TemplateLevel level, Collection<net.minecraft.core.BlockPos> positions, int limiter, Quaternionf rotation, Vector3f size,
  int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {
  public StructureRenderState(TemplateLevel level, Collection<net.minecraft.core.BlockPos> positions, int limiter, Quaternionf rotation, Vector3f size,
                              int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea) {
    this(level, positions, limiter, new Quaternionf(rotation), new Vector3f(size), x0, y0, x1, y1, scale, scissorArea,
         PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
  }
}
