package tconstruct.world;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** OreberryBushItem / OreberryBushSecondItem: the bush item with its berry's tooltip line. */
public class OreberryBushItem extends BlockItem {
    private final String berry;

    public OreberryBushItem(Block block, String berry, Properties properties) {
        super(block, properties);
        this.berry = berry;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(OreberryItem.tooltip(this.berry));
    }
}
