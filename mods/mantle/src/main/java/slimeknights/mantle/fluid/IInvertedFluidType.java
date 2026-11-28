package slimeknights.mantle.fluid;

/**
 * Port 26.3: marks a fluid type that flows upwards without extending {@link InvertedFluidType} (1.20.1 used
 * {@code ClientInvertedFluidType} in {@code initializeClient}); its fluid model gets the {@code _inverted} flowing texture.
 */
public interface IInvertedFluidType {}
