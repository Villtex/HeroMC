package slimeknights.tconstruct.gadgets.client;

import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity;
import slimeknights.tconstruct.gadgets.entity.FancyArmorStandEntity.StandType;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Renderer for fancy armor stands. Port (Teil 27j): stand type and visibility go through the render state. */
public class FancyArmorStandRenderer extends ArmorStandRenderer {
  private static final Map<StandType, Identifier> TEXTURES = new EnumMap<>(StandType.class);
  static {
    Identifier base = TConstruct.getResource("textures/entity/armorstand/");
    for (StandType type : StandType.values()) {
      TEXTURES.put(type, base.withSuffix(type.name().toLowerCase(Locale.ROOT) + ".png"));
    }
  }

  public FancyArmorStandRenderer(Context context) {
    super(context);
  }

  @Override
  public ArmorStandRenderState createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(ArmorStand entity, ArmorStandRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    if (state instanceof State fancy && entity instanceof FancyArmorStandEntity stand) {
      fancy.standType = stand.getStandType();
      fancy.clearHidden = stand.isClearHidden();
      if (fancy.clearHidden) {
        // 1.20.1 checked isInvisibleTo(player), which hides the clear stand instead of drawing it translucent
        state.isInvisibleToPlayer = true;
      }
    }
  }

  @Override
  public Identifier getTextureLocation(ArmorStandRenderState state) {
    if (state instanceof State fancy) {
      return TEXTURES.get(fancy.standType);
    }
    return super.getTextureLocation(state);
  }

  @Override
  protected int getBlockLightLevel(ArmorStand entity, BlockPos pos) {
    if (entity instanceof FancyArmorStandEntity stand && stand.getStandType().isFullbright()) {
      return 15;
    }
    return super.getBlockLightLevel(entity, pos);
  }

  @Override
  protected int getSkyLightLevel(ArmorStand entity, BlockPos pos) {
    if (entity instanceof FancyArmorStandEntity stand && stand.getStandType().isFullbright()) {
      return 15;
    }
    return super.getSkyLightLevel(entity, pos);
  }

  @Override
  protected boolean isBodyVisible(ArmorStandRenderState state) {
    return super.isBodyVisible(state) && !(state instanceof State fancy && fancy.clearHidden);
  }

  /** Render state with the stand type */
  public static class State extends ArmorStandRenderState {
    public StandType standType = StandType.values()[0];
    public boolean clearHidden;
  }
}
