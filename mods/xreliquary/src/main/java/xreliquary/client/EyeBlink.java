package xreliquary.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Render pass 1 of ItemSalamanderEye and ItemWraithEye: with the TimeKeeperHandler time modulo 80 below 7 the eye
 * blinks through the overlays 0, 1, 2, 3, 2, 1, 0; otherwise the base icon. Item model property
 * {@code "xreliquary:eye_blink"} gives the overlay index, or -1 for none.
 */
public record EyeBlink() implements RangeSelectItemModelProperty {
    public static final MapCodec<EyeBlink> MAP_CODEC = MapCodec.unit(new EyeBlink());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        int i = TimeTint.time() % 80;
        if (i >= 7) {
            return -1.0F;
        }
        return i > 2 ? 6 - i : i;
    }

    @Override
    public MapCodec<EyeBlink> type() {
        return MAP_CODEC;
    }
}
