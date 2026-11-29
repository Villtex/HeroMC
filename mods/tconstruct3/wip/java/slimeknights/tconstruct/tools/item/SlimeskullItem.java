package slimeknights.tconstruct.tools.item;

import lombok.Getter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.ArmorType;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.tools.definition.ModifiableArmorMaterial;
import slimeknights.tconstruct.library.tools.item.armor.ModifiableArmorItem;

/**
 * This item is mainly to return the proper model for a slimeskull.
 * <p>Port 26.3: the model (skull on top of the armor model) is attached on the client in {@code ToolClientEvents}.
 */
public class SlimeskullItem extends ModifiableArmorItem {
  /** Model ID for our slimeskull. You may want your own for a custom slimeskull */
  public static final Identifier MODEL_LOCATION = TConstruct.getResource("slimeskull");

  /** Name of the armor model */
  @Getter
  private final Identifier name;

  public SlimeskullItem(ModifiableArmorMaterial material, Identifier name, Properties properties) {
    super(material, ArmorType.HELMET, properties);
    this.name = name;
  }

  public SlimeskullItem(ModifiableArmorMaterial material, Properties properties) {
    this(material, material.getId(), properties);
  }
}
