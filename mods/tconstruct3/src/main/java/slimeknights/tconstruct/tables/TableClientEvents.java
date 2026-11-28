package slimeknights.tconstruct.tables;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import slimeknights.mantle.client.render.InventoryBlockEntityRenderer;
import slimeknights.tconstruct.shared.block.entity.TableBlockEntity;
import slimeknights.tconstruct.tables.block.entity.chest.TinkersChestBlockEntity;
import slimeknights.tconstruct.tables.client.inventory.CraftingStationScreen;
import slimeknights.tconstruct.tables.client.inventory.ModifierWorktableScreen;
import slimeknights.tconstruct.tables.client.inventory.PartBuilderScreen;
import slimeknights.tconstruct.tables.client.inventory.TinkerChestScreen;
import slimeknights.tconstruct.tables.client.inventory.TinkerStationScreen;

import java.util.List;

/**
 * Client events of the tables. Port 26.3: screens through {@link RegisterMenuScreensEvent}, the chest color is a block
 * tint source; the item color of the chest is the {@code minecraft:dye} tint of its item definition.
 */
public final class TableClientEvents {
  private TableClientEvents() {}

  public static void init(IEventBus modBus) {
    modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, TableClientEvents::registerRenderers);
    modBus.addListener(RegisterMenuScreensEvent.class, TableClientEvents::registerScreens);
    modBus.addListener(RegisterColorHandlersEvent.BlockTintSources.class, TableClientEvents::registerBlockColors);
  }

  private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerBlockEntityRenderer(TinkerTables.craftingStationTile.get(), InventoryBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(TinkerTables.tinkerStationTile.get(), InventoryBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(TinkerTables.modifierWorktableTile.get(), InventoryBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(TinkerTables.partBuilderTile.get(), InventoryBlockEntityRenderer::new);
  }

  private static void registerScreens(RegisterMenuScreensEvent event) {
    event.register(TinkerTables.craftingStationContainer.get(), CraftingStationScreen::new);
    event.register(TinkerTables.tinkerStationContainer.get(), TinkerStationScreen::new);
    event.register(TinkerTables.partBuilderContainer.get(), PartBuilderScreen::new);
    event.register(TinkerTables.modifierWorktableContainer.get(), ModifierWorktableScreen::new);
    event.register(TinkerTables.tinkerChestContainer.get(), TinkerChestScreen::new);
  }

  private static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
    event.register(List.of(new BlockTintSource() {
      @Override
      public int color(BlockState state) {
        return 0xFF000000 | TinkersChestBlockEntity.DEFAULT_COLOR;
      }

      @Override
      public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof TinkersChestBlockEntity chest) {
          return 0xFF000000 | chest.getColor();
        }
        return color(state);
      }
    }), TinkerTables.tinkersChest.get());
  }
}
