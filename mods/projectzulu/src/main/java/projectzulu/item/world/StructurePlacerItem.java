package projectzulu.item.world;

import hexxit.worldgen152.OldLiveGen;
import hexxit.worldgen152.core.populate.OldGen;
import hexxit.worldgen152.core.populate.OldWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import projectzulu.gen.ZuluWorldGen;

import java.util.Random;

/**
 * ItemStructurePlacer (item id 5097 + 256, one item per damage today): drawn like a bow for at most 16 ticks; let go
 * before that and the structure is built where the player stands ({@code StructureManager.tryToGenerateSpecificStructure},
 * no biome or terrain checks), one is used up outside creative. Held the full 16 ticks, the use simply ends (1.5.2
 * called onEaten then, which did nothing). Rarity rare, the paper icon.
 */
public class StructurePlacerItem extends Item {
    /** Blocks the builders may touch around the spot: pyramid ±26/−13/+27, labyrinth ±22 to +31 in z, −12/+16. */
    private static final int RADIUS = 32;
    private static final int DEPTH = 16;
    private static final int HEIGHT = 32;

    /** Index into {@link ZuluWorldGen#PLACER_STRUCTURES} (the item damage of 1.5.2). */
    private final int kind;

    public StructurePlacerItem(int kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 16;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (level instanceof ServerLevel server) {
            // (int) posX of 1.5.2 rounds towards zero; Ycoord = posY - 1, the pyramid takes it, the others Ycoord + 1
            int x = (int) player.getX();
            int z = (int) player.getZ();
            int y = Mth.floor(player.getY()) - (this.kind == 1 ? 1 : 0);
            place(server, this.kind, new Random(server.getRandom().nextLong()), x, y, z);
        }
        stack.consume(1, player);
        return true;
    }

    /** Builds structure {@code kind} at x/y/z in the live level. */
    public static boolean place(ServerLevel level, int kind, Random random, int x, int y, int z) {
        OldGen gen = new OldGen() {
            @Override
            public boolean generate(OldWorld world, Random rand, int gx, int gy, int gz) {
                return ZuluWorldGen.placeStructure(kind, world, rand, gx, gy, gz);
            }
        };
        return OldLiveGen.build(level, gen, random, x, y, z, RADIUS, DEPTH, HEIGHT);
    }
}
