package slimeknights.tconstruct.library.tools.item.armor;

import lombok.Getter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.ArmorType;
import slimeknights.tconstruct.library.tools.definition.ModifiableArmorMaterial;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;

/**
 * Armor model that applies multiple texture layers in order.
 * <p>Port 26.3: the armor model ({@code ArmorModelManager.ArmorModelDispatcher}) is attached on the client in
 * {@code ToolClientEvents} through {@code RegisterClientExtensionsEvent} using {@link #getName()}.
 */
public class MultilayerArmorItem extends ModifiableArmorItem {
  /** Name of the armor model */
  @Getter
  private final Identifier name;
  public MultilayerArmorItem(ModifiableArmorMaterial material, ArmorType slot, Properties properties) {
    this(material, slot, properties, material.getId());
  }

  public MultilayerArmorItem(ModifiableArmorMaterial material, ArmorType slot, Properties properties, Identifier name) {
    super(material, slot, properties);
    this.name = name;
  }

  public MultilayerArmorItem(DummyArmorMaterial material, ArmorType slot, Properties properties, ToolDefinition toolDefinition) {
    this(material, slot, properties, toolDefinition, material.getId());
  }

  public MultilayerArmorItem(DummyArmorMaterial material, ArmorType slot, Properties properties, ToolDefinition toolDefinition, Identifier name) {
    super(material, slot, properties, toolDefinition);
    this.name = name;
  }
}
