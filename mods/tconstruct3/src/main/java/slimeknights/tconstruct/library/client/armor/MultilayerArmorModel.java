package slimeknights.tconstruct.library.client.armor;

import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager.ArmorModel;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.ArmorTexture;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier.TextureType;

/**
 * Armor model that just applies the list of textures.
 * <p>Port (Teil 27h2): no longer a {@code Model}; renders the layers of an {@link ArmorModel} through an
 * {@link ArmorRenderContext} (see {@link TinkerArmorLayer}).
 */
public final class MultilayerArmorModel {
  private MultilayerArmorModel() {}

  /**
   * Renders all layers of the armor model
   * @param context  Context holding the model of the slot
   * @param stack    Armor stack
   * @param type     Texture type of the slot
   * @param model    Armor model
   * @param wings    Switches the context to the wings model and back, null if the stack has no wings
   */
  public static void render(ArmorRenderContext context, ItemStack stack, TextureType type, ArmorModel model, @Nullable WingsRenderer wings) {
    if (model.layers().isEmpty()) {
      return;
    }
    boolean armorGlint = stack.hasFoil();
    for (ArmorTextureSupplier textureSupplier : model.layers()) {
      ArmorTexture texture = textureSupplier.getArmorTexture(stack, type, context.registryAccess());
      if (texture != ArmorTexture.EMPTY) {
        texture.renderTexture(context, armorGlint);
        armorGlint = false;
      }
    }
    if (wings != null) {
      boolean wingGlint = stack.hasFoil();
      wings.begin(context);
      for (ArmorTextureSupplier textureSupplier : model.layers()) {
        ArmorTexture texture = textureSupplier.getArmorTexture(stack, TextureType.WINGS, context.registryAccess());
        if (texture != ArmorTexture.EMPTY) {
          texture.renderTexture(context, wingGlint);
          wingGlint = false;
        }
      }
      wings.end(context);
    }
  }

  /** Switches the context to the wings model and back */
  public interface WingsRenderer {
    /** Called before the wing layers */
    void begin(ArmorRenderContext context);
    /** Called after the wing layers */
    void end(ArmorRenderContext context);
  }
}
