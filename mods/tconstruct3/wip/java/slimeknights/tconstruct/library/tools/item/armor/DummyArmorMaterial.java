package slimeknights.tconstruct.library.tools.item.armor;

import lombok.Getter;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import slimeknights.mantle.registration.object.IdAwareObject;

/**
 * Name and equip sound of an armor set.
 * <p>Port 26.3: the vanilla {@code ArmorMaterial} is a record of stats Tinkers never used, so this no longer implements it.
 */
@Getter
public class DummyArmorMaterial implements IdAwareObject {
  private final Identifier id;
  private final Holder<SoundEvent> equipSound;

  public DummyArmorMaterial(Identifier id, SoundEvent equipSound) {
    this.id = id;
    this.equipSound = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(equipSound);
  }

  /** Name of the material, the ID as text */
  public String getName() {
    return id.toString();
  }
}
