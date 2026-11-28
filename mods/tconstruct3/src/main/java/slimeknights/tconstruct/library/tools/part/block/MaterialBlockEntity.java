package slimeknights.tconstruct.library.tools.part.block;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.model.data.ModelData;
import slimeknights.mantle.block.entity.MantleBlockEntity;
import slimeknights.mantle.util.RetexturedHelper;
import slimeknights.tconstruct.library.client.model.ModelProperties;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.tools.TinkerToolParts;

import javax.annotation.Nonnull;
import java.util.Objects;

import static slimeknights.tconstruct.library.tools.part.IMaterialItem.MATERIAL_TAG;

/** Block entity logic for {@link MaterialBlock} */
public class MaterialBlockEntity extends MantleBlockEntity {
  @Nonnull
  @Getter
  private MaterialVariantId material = MaterialId.UNKNOWN;

  /** Constructor for addons to register a new block entity for their material blocks */
  public MaterialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
    super(type, pos, state);
  }

  /** Constructor for our material blocks. */
  public MaterialBlockEntity(BlockPos pos, BlockState state) {
    this(TinkerToolParts.materialBlock.get(), pos, state);
  }

  @Override
  public ModelData getModelData() {
    return ModelData.builder().with(ModelProperties.MATERIAL, material).build();
  }

  /** Called to update the material on the block. */
  public void setMaterial(MaterialVariantId material) {
    MaterialVariantId oldMaterial = this.material;
    // TODO: resolve redirects?
    this.material = material;
    if (!oldMaterial.equals(material)) {
      setChangedFast();
      RetexturedHelper.onTextureUpdated(this);
    }
  }

  @Override
  protected boolean shouldSyncOnUpdate() {
    return true;
  }

  @Override
  protected void saveSynced(net.minecraft.world.level.storage.ValueOutput output) {
    super.saveSynced(output);
    if (material != MaterialId.UNKNOWN) {
      output.putString(MATERIAL_TAG, material.toString());
    }
  }

  @Override
  protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
    super.loadAdditional(input);
    input.getString(MATERIAL_TAG).ifPresent(name -> {
      material = Objects.requireNonNullElse(MaterialVariantId.tryParse(name), MaterialId.UNKNOWN);
      RetexturedHelper.onTextureUpdated(this);
    });
  }

  /* Port 26.3: the material is the tconstruct3:material component of the item */

  @Override
  protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter components) {
    super.applyImplicitComponents(components);
    MaterialVariantId material = components.get(slimeknights.tconstruct.library.tools.nbt.ToolDataComponents.MATERIAL.get());
    if (material != null) {
      this.material = material;
    }
  }

  @Override
  protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
    super.collectImplicitComponents(components);
    if (material != MaterialId.UNKNOWN) {
      components.set(slimeknights.tconstruct.library.tools.nbt.ToolDataComponents.MATERIAL.get(), material);
    }
  }

  @Override
  public void removeComponentsFromTag(net.minecraft.world.level.storage.ValueOutput output) {
    super.removeComponentsFromTag(output);
    output.discard(MATERIAL_TAG);
  }
}
