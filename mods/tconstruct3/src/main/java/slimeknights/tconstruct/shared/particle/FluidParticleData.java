package slimeknights.tconstruct.shared.particle;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Particle data for a fluid particle.
 * Port 26.3: particle options are read with a map codec (also in commands) and synced with a stream codec.
 */
public record FluidParticleData(ParticleType<FluidParticleData> type, FluidStack fluid) implements ParticleOptions {
  @Override
  public ParticleType<FluidParticleData> getType() {
    return type;
  }

  /** 1.20.1 getter */
  public FluidStack getFluid() {
    return fluid;
  }

  /** Particle type for a fluid particle */
  public static class Type extends ParticleType<FluidParticleData> {
    private final MapCodec<FluidParticleData> codec = FluidStack.MAP_CODEC.xmap(fluid -> new FluidParticleData(this, fluid), FluidParticleData::fluid);
    private final StreamCodec<RegistryFriendlyByteBuf, FluidParticleData> streamCodec = FluidStack.STREAM_CODEC.map(fluid -> new FluidParticleData(this, fluid), FluidParticleData::fluid);

    public Type() {
      super(false);
    }

    @Override
    public MapCodec<FluidParticleData> codec() {
      return codec;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, FluidParticleData> streamCodec() {
      return streamCodec;
    }
  }
}
