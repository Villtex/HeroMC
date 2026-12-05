package legendgear.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import legendgear.item.AmmoBagItem;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The count digits over the quiver and the bomb bag (render passes 1-3 of Quiver/ItemBombBag). As item model property
 * "legendgear:ammo_digit" it gives the digit at the place (0 ones, 1 tens, 2 hundreds), or -1 where the original drew
 * its blank icon (tens below 10, hundreds below 100). As tint source it gives the digit colour: grey for an empty bag,
 * yellow for a full one, else white.
 */
public record AmmoDigit(int place) implements RangeSelectItemModelProperty, ItemTintSource {
    public static final MapCodec<AmmoDigit> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.optionalFieldOf("place", 0).forGetter(AmmoDigit::place)).apply(i, AmmoDigit::new));

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        int count = AmmoBagItem.ammo(stack);
        if (this.place == 1 && count < 10 || this.place == 2 && count < 100) {
            return -1.0F;
        }
        return (int) (count / Math.pow(10, this.place)) % 10;
    }

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        int count = AmmoBagItem.ammo(stack);
        if (this.place == 0 && count == 0) {
            return 0xFFAAAAAA;
        }
        return stack.getItem() instanceof AmmoBagItem bag && count >= bag.capacity() ? 0xFFFFFF55 : 0xFFFFFFFF;
    }

    @Override
    public MapCodec<AmmoDigit> type() {
        return CODEC;
    }
}
