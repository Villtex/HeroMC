package slimeknights.mantle.plugin.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.screen.MultiModuleScreen;
import slimeknights.mantle.plugin.jei.entity.EntityIngredientHelper;
import slimeknights.mantle.plugin.jei.entity.EntityIngredientRenderer;
import slimeknights.mantle.recipe.ingredient.EntityIngredient.EntityInput;

import java.util.Collections;
import java.util.List;

/**
 * JEI plugin of Mantle: the entity ingredient type (used by Tinkers' entity melting and severing) and the extra areas
 * of module screens. 26.3: the crafting extension for {@code ShapedRetexturedRecipe} is gone, the recipe is a vanilla
 * shaped recipe that JEI shows from its display (no texture focus link).
 */
@JeiPlugin
public class JEIPlugin implements IModPlugin {
  @Override
  public Identifier getPluginUid() {
    return Mantle.getResource("jei");
  }

  @Override
  public void registerIngredients(IModIngredientRegistration registration) {
    registration.register(MantleJEIConstants.ENTITY_TYPE, Collections.emptyList(), new EntityIngredientHelper(), new EntityIngredientRenderer(16),
                          EntityType.CODEC.xmap(EntityInput::new, EntityInput::type));
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  @Override
  public void registerGuiHandlers(IGuiHandlerRegistration registration) {
    registration.addGuiContainerHandler((Class) MultiModuleScreen.class, new MultiModuleContainerHandler());
  }

  private static class MultiModuleContainerHandler implements IGuiContainerHandler<MultiModuleScreen<?>> {
    @Override
    public List<Rect2i> getGuiExtraAreas(MultiModuleScreen<?> guiContainer) {
      return guiContainer.getModuleAreas();
    }
  }
}
