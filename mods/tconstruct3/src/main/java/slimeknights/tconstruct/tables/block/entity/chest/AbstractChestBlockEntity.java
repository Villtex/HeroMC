package slimeknights.tconstruct.tables.block.entity.chest;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.library.utils.LazyOptional;
import slimeknights.mantle.inventory.compat.IItemHandler;
import slimeknights.mantle.block.entity.NameableBlockEntity;
import slimeknights.tconstruct.tables.block.entity.inventory.IChestItemHandler;
import slimeknights.tconstruct.tables.menu.TinkerChestContainerMenu;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Shared base logic for all Tinkers' chest tile entities */
public abstract class AbstractChestBlockEntity extends NameableBlockEntity {
  private static final String KEY_ITEMS = "Items";

  @Getter
  private final IChestItemHandler itemHandler;
  protected AbstractChestBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Component name, IChestItemHandler itemHandler) {
    super(type, pos, state, name);
    itemHandler.setParent(this);
    this.itemHandler = itemHandler;
  }

  // Port 26.3: the item handler is the capability Capabilities.Item.BLOCK, registered in TinkerTables

  @Nullable
  @Override
  public AbstractContainerMenu createMenu(int menuId, Inventory playerInventory, Player playerEntity) {
    return new TinkerChestContainerMenu(menuId, playerInventory, this);
  }

  /**
   * Checks if the given item should be inserted into the chest on interact
   * @param player    Player inserting
   * @param heldItem  Stack to insert
   * @return  Return true
   */
  public boolean canInsert(Player player, ItemStack heldItem) {
    return true;
  }

  @Override
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    // we don't care about the size and need it here for compat with old worlds
    itemHandler.serializeItems(output);
  }

  /** Reads the inventory */
  public void readInventory(ValueInput input) {
    itemHandler.deserializeItems(input);
  }

  /** Port 26.3: drops the contents through the block (1.20.1 Block#onRemove) */
  @Override
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    super.preRemoveSideEffects(pos, state);
    if (level != null && state.getBlock() instanceof slimeknights.mantle.block.InventoryBlock block) {
      block.onInventoryRemoved(state, level, pos, itemHandler);
    }
  }

  /* Port 26.3: the contents are the container component of the item (1.20.1: TinkerData.Items) */

  @Override
  protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter components) {
    super.applyImplicitComponents(components);
    net.minecraft.world.item.component.ItemContainerContents contents = components.get(net.minecraft.core.component.DataComponents.CONTAINER);
    if (contents != null) {
      net.minecraft.core.NonNullList<ItemStack> stacks = net.minecraft.core.NonNullList.withSize(itemHandler.getSlots(), ItemStack.EMPTY);
      contents.copyInto(stacks);
      for (int i = 0; i < stacks.size(); i++) {
        itemHandler.setStackInSlot(i, stacks.get(i));
      }
    }
  }

  @Override
  protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
    super.collectImplicitComponents(components);
    java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
    for (int i = 0; i < itemHandler.getSlots(); i++) {
      stacks.add(itemHandler.getStackInSlot(i));
    }
    if (stacks.stream().anyMatch(stack -> !stack.isEmpty())) {
      components.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(stacks));
    }
  }

  @Override
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    readInventory(input);
  }
}
