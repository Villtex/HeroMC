package slimeknights.tconstruct.world;

import hexxit.worldgen152.HexxitWorldType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SkullBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import slimeknights.tconstruct.common.config.Config;

/**
 * Game events of the world module. Hexxit: head drops only in Hexxit Integrated (Teil 27 world type rule).
 * The ancient tool trade of the wandering trader (1.20.1 WandererTradesEvent) is data in 26.3 (trade sets), see TODO.md.
 */
public class WorldEvents {
  private WorldEvents() {}

  public static void register() {
    NeoForge.EVENT_BUS.addListener(LivingVisibilityEvent.class, WorldEvents::livingVisibility);
    NeoForge.EVENT_BUS.addListener(LivingDropsEvent.class, WorldEvents::creeperKill);
  }

  /* Heads */

  static void livingVisibility(LivingVisibilityEvent event) {
    Entity lookingEntity = event.getLookingEntity();
    if (lookingEntity == null) {
      return;
    }
    ItemStack helmet = event.getEntity().getItemBySlot(EquipmentSlot.HEAD);
    Item item = helmet.getItem();
    if (item != Items.AIR && TinkerWorld.headItems.contains(item)) {
      if (lookingEntity.getType() == ((TinkerHeadType)((SkullBlock)((BlockItem)item).getBlock()).getType()).getType()) {
        event.modifyVisibility(0.5f);
      }
    }
  }

  static void creeperKill(LivingDropsEvent event) {
    DamageSource source = event.getSource();
    LivingEntity dying = event.getEntity();
    if (source != null && dying.level() instanceof ServerLevel level && !HexxitWorldType.isLegacy(level)) {
      Entity entity = source.getEntity();
      if (entity instanceof Creeper creeper) {
        if (creeper.canDropMobsSkull()) {
          TinkerHeadType headType = TinkerHeadType.fromEntityType(dying.getType());
          if (headType != null && Config.COMMON.headDrops.get(headType).get()) {
            creeper.increaseDroppedSkulls();
            ItemEntity drop = dying.spawnAtLocation(level, TinkerWorld.heads.get(headType));
            if (drop != null) {
              event.getDrops().add(drop);
            }
          }
        }
      }
    }
  }
}
