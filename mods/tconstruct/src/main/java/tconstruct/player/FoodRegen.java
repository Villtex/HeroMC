package tconstruct.player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import tconstruct.TConstruct;

/**
 * TFoodStats, the part that differs from vanilla with the pack configuration ("Passive Health Regen" on, no alpha
 * options): a player heals 1 health every 80 ticks from a food level of 12 + 2 × difficulty (12 peaceful, 14 easy,
 * 16 normal, 18 hard) instead of 18. Like the original, only after a respawn: {@code TPlayerHandler.onPlayerRespawn}
 * put a {@code TFoodStats} into the new player, {@code onPlayerLogin} did not (the next login has vanilla hunger
 * again). Only in Hexxit Legacy.
 *
 * <p>Vanilla 26.3 still runs: from 18 on its own regeneration heals (with the saturation boost at 20 and the
 * exhaustion per heart, which TFoodStats did not have), starvation is the same in both. This tick only adds the band
 * between the Tinkers threshold and 18, with its own 80-tick timer.
 */
public final class FoodRegen {
    private static final int VANILLA_THRESHOLD = 18;
    /** Players with a TFoodStats: respawned since their login. */
    private static final Set<UUID> RESPAWNED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Integer> TIMERS = new ConcurrentHashMap<>();

    private FoodRegen() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, e -> RESPAWNED.add(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> {
            RESPAWNED.remove(e.getEntity().getUUID());
            TIMERS.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
    }

    private static void tick(ServerPlayer player) {
        UUID id = player.getUUID();
        if (!RESPAWNED.contains(id) || !TConstruct.active()) {
            return;
        }
        ServerLevel level = player.level();
        int food = player.getFoodData().getFoodLevel();
        int threshold = 12 + 2 * level.getDifficulty().getId();
        if (food >= threshold && food < VANILLA_THRESHOLD && player.isHurt() && !player.isDeadOrDying()
                && level.getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION)) {
            int timer = TIMERS.merge(id, 1, Integer::sum);
            if (timer >= 80) {
                player.heal(1.0F);
                TIMERS.put(id, 0);
            }
        } else {
            TIMERS.remove(id);
        }
    }
}
