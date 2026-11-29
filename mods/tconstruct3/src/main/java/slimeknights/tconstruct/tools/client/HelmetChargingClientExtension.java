package slimeknights.tconstruct.tools.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.tools.modifiers.effect.HelmetChargingEffect;

/**
 * Renders the charge bar of {@link HelmetChargingEffect} over its icon.
 * <p>Port (Teil 27h2) of the client extension in 1.20.1 {@code HelmetChargingEffect#initializeClient}: mob effect
 * icons are sprites of the GUI atlas ({@code <ns>:mob_effect/<name>}).
 */
public class HelmetChargingClientExtension implements IClientMobEffectExtensions {
  private static final Identifier BAR = TConstruct.getResource("mob_effect/helmet_charging_bar");

  @Override
  public boolean isVisibleInInventory(MobEffectInstance instance) {
    return false;
  }

  @Override
  public boolean extractHudIcon(MobEffectInstance instance, Hud hud, GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
    // start by drawing the original texture, skip alpha
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(instance.getEffect()), x, y, width, height);

    // if the helmet has a drawtime, render the extra bar
    Minecraft mc = Minecraft.getInstance();
    if (mc.player != null) {
      ItemStack helmet = mc.player.getItemBySlot(EquipmentSlot.HEAD);
      if (!helmet.isEmpty()) {
        // if we have a drawtime, draw the bar overlaying the icon
        int duration = instance.getDuration();
        int drawtime = ModifierUtil.getPersistentInt(helmet, GeneralInteractionModifierHook.KEY_DRAWTIME, 0);
        int dd = drawtime + 20;
        if (drawtime > 0 && duration < dd) {
          int barHeight;
          if (duration < 20) {
            barHeight = 18;
          } else {
            barHeight = (dd - duration) * 18 / drawtime;
          }
          int yOffset = 18 - barHeight;
          if (barHeight > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BAR, 18, 18, 0, yOffset, x, y + yOffset, 18, barHeight);
          }
        }
      }
    }
    return true;
  }
}
