package tconstruct.world;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * OreBerries: the essence berry gives 3 to 6 experience on right-click (and is used up outside creative mode). The
 * tooltip line ({@code addInformation}: "Sweet Irony", ...) is shared with the bush item ({@link OreberryBushItem}).
 */
public class OreberryItem extends Item {
    private final boolean essence;
    private final String berry;

    public OreberryItem(String berry, Properties properties) {
        super(properties);
        this.berry = berry;
        this.essence = "essence".equals(berry);
    }

    /** The grey tooltip line of a berry and its bush. */
    public static Component tooltip(String berry) {
        return Component.translatable("tooltip.tconstruct.oreberry." + berry).withStyle(ChatFormatting.GRAY);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(tooltip(this.berry));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!this.essence) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 1.0, player.getZ(), level.getRandom().nextInt(4) + 3));
        }
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
