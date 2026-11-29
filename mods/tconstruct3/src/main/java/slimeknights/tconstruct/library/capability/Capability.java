package slimeknights.tconstruct.library.capability;

/**
 * Port: token for the Forge capabilities the 1.20.1 smeltery asks its block entities for (NeoForge 26.3 has typed
 * {@code BlockCapability}/{@code ItemCapability} lookups instead). Tinkers block entities keep their 1.20.1
 * {@code getCapability(Capability, Direction)} methods with {@link ICapabilityBlockEntity}; {@link TinkerCapabilities}
 * asks them directly and falls back to NeoForge for blocks of other mods.
 */
public final class Capability<T> {
  private final String name;

  Capability(String name) {
    this.name = name;
  }

  @Override
  public String toString() {
    return "Capability[" + name + "]";
  }
}
