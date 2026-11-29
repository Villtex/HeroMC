package slimeknights.tconstruct.library.client.armor.texture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.client.armor.ArmorRenderContext;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.modules.cosmetic.TrimModule;

import java.util.HashMap;
import java.util.Map;

/**
 * Handles fetching textures for armor trims.
 * <p>Port 26.3: trims are no longer sprites in an armor trim atlas. Like the vanilla equipment renderer, the pattern
 * texture {@code <ns>:textures/trims/entity/humanoid[_leggings]/<pattern>.png} is recolored with the palette of the
 * trim material by the {@link PalettedTextureManager}.
 */
public record TrimArmorTextureSupplier(ModifierId modifier, Identifier patternKey, Identifier materialKey) implements ArmorTextureSupplier {
  /** Default instant using the tinkers modifier */
  public static TrimArmorTextureSupplier INSTANCE = new TrimArmorTextureSupplier(TinkerModifiers.trim.getId());
  public static final RecordLoadable<TrimArmorTextureSupplier> LOADER = RecordLoadable.create(ModifierId.PARSER.defaultField("modifier", TinkerModifiers.trim.getId(), TrimArmorTextureSupplier::modifier), TrimArmorTextureSupplier::new);

  /* Caches */
  private static final Map<String,ArmorTexture> ARMOR_CACHE = new HashMap<>();
  private static final Map<String,ArmorTexture> LEGGING_CACHE = new HashMap<>();
  /** Listener to clear caches associated with trim textures */
  public static final ResourceManagerReloadListener CACHE_INVALIDATOR = manager -> {
    ARMOR_CACHE.clear();
    LEGGING_CACHE.clear();
  };

  /** @apiNote use {@link #TrimArmorTextureSupplier(ModifierId)} */
  @Internal
  public TrimArmorTextureSupplier {}

  public TrimArmorTextureSupplier(ModifierId modifier) {
    this(modifier, TrimModule.patternKey(modifier), TrimModule.materialKey(modifier));
  }

  @Override
  public ArmorTexture getArmorTexture(ItemStack stack, TextureType textureType, RegistryAccess access) {
    if (textureType != TextureType.WINGS) {
      String patternId = ModifierUtil.getPersistentString(stack, patternKey);
      String materialId = ModifierUtil.getPersistentString(stack, materialKey);
      if (!patternId.isEmpty() && !materialId.isEmpty()) {
        String key = patternId + '#' + materialId;
        Map<String,ArmorTexture> cache = textureType == TextureType.LEGGINGS ? LEGGING_CACHE : ARMOR_CACHE;
        ArmorTexture texture = cache.get(key);
        if (texture != null) {
          return texture;
        }
        Identifier patternLocation = Identifier.tryParse(patternId);
        Identifier materialLocation = Identifier.tryParse(materialId);
        TrimPattern pattern = patternLocation == null ? null : access.lookupOrThrow(Registries.TRIM_PATTERN).getValue(patternLocation);
        TrimMaterial material = materialLocation == null ? null : access.lookupOrThrow(Registries.TRIM_MATERIAL).getValue(materialLocation);
        texture = ArmorTexture.EMPTY;
        if (pattern != null && material != null) {
          Identifier patternAsset = pattern.assetId();
          Identifier base = patternAsset.withPath(path -> textureType.layerType.trimAssetPrefix() + "/" + path);
          texture = new TrimArmorTexture(base, material.paletteId(), pattern.decal());
        }
        cache.put(key, texture);
        return texture;
      }
    }
    return ArmorTexture.EMPTY;
  }

  @Override
  public RecordLoadable<TrimArmorTextureSupplier> getLoader() {
    return LOADER;
  }

  /** Implementation of an armor texture for armor trims */
  public record TrimArmorTexture(Identifier base, Identifier palette, boolean decal) implements ArmorTexture {
    @Override
    public void renderTexture(ArmorRenderContext context, boolean hasGlint) {
      // ignoring glint as odds are very low trim texture is the first one
      PalettedTextureManager.Handle handle = Minecraft.getInstance().getPalettedTextureManager().getOrPrepare(base, palette);
      context.submit(RenderTypes.armorTrim(handle.textureLocation(), decal), context.light(), -1, handle);
    }
  }
}
