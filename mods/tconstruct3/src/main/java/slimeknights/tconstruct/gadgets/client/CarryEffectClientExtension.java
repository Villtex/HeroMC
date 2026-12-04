package slimeknights.tconstruct.gadgets.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import slimeknights.tconstruct.TConstruct;

/**
 * Icon of the piggyback carry effect per amplifier (1.20.1: {@code PiggyBackPackItem.CarryPotionEffect#initializeClient}).
 * Sprites from {@code textures/mob_effect/carry*.png} in the GUI atlas ({@code mob_effect/} prefix, as vanilla).
 */
public class CarryEffectClientExtension implements IClientMobEffectExtensions {
  private static final Identifier[] ICONS = {
    TConstruct.getResource("mob_effect/carry"),
    TConstruct.getResource("mob_effect/carry_2"),
    TConstruct.getResource("mob_effect/carry_3")
  };

  /** Common logic to render the icon */
  private static void extractIcon(MobEffectInstance effect, GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
    int amplifier = Math.clamp(effect.getAmplifier(), 0, ICONS.length - 1);
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICONS[amplifier], x, y, width, height, color);
  }

  @Override
  public boolean extractInventoryIcon(MobEffectInstance instance, AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
    extractIcon(instance, graphics, x, y, width, height, color);
    return true;
  }

  @Override
  public boolean extractHudIcon(MobEffectInstance instance, Hud hud, GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
    extractIcon(instance, graphics, x, y, width, height, color);
    return true;
  }
}
