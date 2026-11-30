package slimeknights.tconstruct.world.client;

import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.world.item.ItemStack;

/** Render state of the Tinkers slimes: metal texture and the helmet for {@link SlimeArmorLayer} */
public class TinkerSlimeRenderState extends SlimeRenderState {
  /** If true, the slime uses the metal texture */
  public boolean metal;
  /** Copy of the helmet the slime wears */
  public ItemStack headEquipment = ItemStack.EMPTY;
}
