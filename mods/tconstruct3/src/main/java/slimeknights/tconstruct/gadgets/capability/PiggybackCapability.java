package slimeknights.tconstruct.gadgets.capability;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import slimeknights.tconstruct.library.tools.capability.TinkerDataCapability;

/** 26.3: the piggyback handler is a (not saved) data attachment of players instead of a capability */
public class PiggybackCapability {
  public static final DeferredHolder<AttachmentType<?>, AttachmentType<PiggybackHandler>> PIGGYBACK = TinkerDataCapability.ATTACHMENT_TYPES.register("piggyback",
    () -> AttachmentType.<PiggybackHandler>builder(holder -> new PiggybackHandler(holder instanceof Player player ? player : null)).build());

  private PiggybackCapability() {}

  /** Registers this capability (the attachment type is in the data capability register) */
  public static void register() {
    PIGGYBACK.getId();
  }

  /** Gets the handler of the given entity, or null if it is no player */
  public static PiggybackHandler get(Entity entity) {
    return entity instanceof Player ? entity.getData(PIGGYBACK) : null;
  }
}
