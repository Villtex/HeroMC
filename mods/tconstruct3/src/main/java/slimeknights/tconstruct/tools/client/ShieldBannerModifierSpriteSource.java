package slimeknights.tconstruct.tools.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import slimeknights.tconstruct.TConstruct;

/**
 * Sprite source creating modifier textures for banners using shield banner textures
 * ({@code "type": "tconstruct3:shield_banner_to_modifier"} in {@code atlases/blocks.json}).
 * <p>
 * Port (Teil 27g2): placeholder that accepts the entry and adds no sprites, so the rest of the Tinkers block atlas
 * (GUI pattern icons, modifier icons, fluids, armor trims) loads; an unknown type dropped the whole file. The banner
 * crop of 1.20.1 comes with the shield in Teil 27h.
 */
public enum ShieldBannerModifierSpriteSource implements SpriteSource {
  INSTANCE;

  public static final Identifier ID = TConstruct.getResource("shield_banner_to_modifier");
  public static final MapCodec<ShieldBannerModifierSpriteSource> CODEC = MapCodec.unit(INSTANCE);

  @Override
  public void run(ResourceManager manager, Output output) {}

  @Override
  public MapCodec<? extends SpriteSource> codec() {
    return CODEC;
  }
}
