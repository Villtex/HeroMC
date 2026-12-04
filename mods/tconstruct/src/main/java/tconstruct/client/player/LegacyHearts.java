package tconstruct.client.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import tconstruct.TConstruct;

/**
 * TClientEvents.renderHealthbar: health above 20 shows as colored hearts ({@code newhearts.png}) over the one row of
 * red hearts, a new color for every further 20 health, not with poison or wither. Only in Hexxit Legacy (Integrated
 * has Mantle's extra hearts).
 *
 * <p>1.5.2 drew one row of ten heart containers whatever the max health; vanilla 26.3 adds rows. So the vanilla
 * layer {@code player_health} is replaced: {@code Hud.extractHealthLevel/extractHearts} with max health, health and
 * the blink health capped at 20 (absorption as in vanilla after the containers), then the original overlay on top.
 */
public final class LegacyHearts {
    private static final Identifier NEW_HEARTS = TConstruct.id("textures/gui/newhearts.png");
    private static final int CAP = 20;

    private final RandomSource random = RandomSource.create();
    private int lastHealth;
    private int displayHealth;
    private long lastHealthTime;
    private long healthBlinkTime;

    private LegacyHearts() {
    }

    public static void register() {
        LegacyHearts hearts = new LegacyHearts();
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, RenderGuiLayerEvent.Pre.class, hearts::render);
    }

    private void render(RenderGuiLayerEvent.Pre event) {
        if (event.isCanceled() || !VanillaGuiLayers.PLAYER_HEALTH.equals(event.getName()) || !TConstruct.active()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.hud.isHidden() || mc.gameMode == null || !mc.gameMode.canHurtPlayer()
                || !(mc.getCameraEntity() instanceof Player player) || mc.level == null) {
            return;
        }
        Hud hud = mc.gui.hud;
        GuiGraphicsExtractor graphics = event.getGuiGraphics();

        // Hud.extractHealthLevel
        int tickCount = hud.getGuiTicks();
        int currentHealth = Mth.ceil(player.getHealth());
        boolean blink = this.healthBlinkTime > tickCount && (this.healthBlinkTime - tickCount) / 3L % 2L == 1L;
        long timeMillis = Util.getMillis();
        if (currentHealth < this.lastHealth && player.getInvulnerableTime() > 0) {
            this.lastHealthTime = timeMillis;
            this.healthBlinkTime = tickCount + 20;
        } else if (currentHealth > this.lastHealth && player.getInvulnerableTime() > 0) {
            this.lastHealthTime = timeMillis;
            this.healthBlinkTime = tickCount + 10;
        }
        if (timeMillis - this.lastHealthTime > 1000L) {
            this.displayHealth = currentHealth;
            this.lastHealthTime = timeMillis;
        }
        this.lastHealth = currentHealth;
        int oldHealth = this.displayHealth;
        this.random.setSeed(tickCount * 312871L);
        int xLeft = graphics.guiWidth() / 2 - 91;
        int yLineBase = graphics.guiHeight() - hud.leftHeight;
        float maxHealth = Math.min(CAP, Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), Math.max(oldHealth, currentHealth)));
        int absorption = Mth.ceil(player.getAbsorptionAmount());
        int numHealthRows = Mth.ceil((maxHealth + absorption) / 2.0F / 10.0F);
        int healthRowHeight = Math.max(10 - (numHealthRows - 2), 3);
        hud.leftHeight += (numHealthRows - 1) * healthRowHeight + 10;
        int heartOffsetIndex = player.hasEffect(MobEffects.REGENERATION) ? tickCount % Mth.ceil(maxHealth + 5.0F) : -1;

        int[] offsets = new int[10];
        hearts(graphics, player, xLeft, yLineBase, healthRowHeight, heartOffsetIndex, maxHealth,
                Math.min(currentHealth, CAP), Math.min(oldHealth, CAP), absorption, blink, offsets);
        if (!player.hasEffect(MobEffects.WITHER) && !player.hasEffect(MobEffects.POISON)) {
            colored(graphics, xLeft, yLineBase, currentHealth, offsets);
        }

        event.setCanceled(true);
        // others may still want to respond in post
        NeoForge.EVENT_BUS.post(new RenderGuiLayerEvent.Post(graphics, event.getPartialTick(), event.getName(), event.getLayer()));
    }

    /** Hud.extractHearts; remembers the offsets of the first row for the colored hearts. */
    private void hearts(GuiGraphicsExtractor graphics, Player player, int xLeft, int yLineBase, int healthRowHeight, int heartOffsetIndex,
                        float maxHealth, int currentHealth, int oldHealth, int absorption, boolean blink, int[] offsets) {
        boolean withered = player.hasEffect(MobEffects.WITHER) && !player.hasEffect(MobEffects.POISON);
        Hud.HeartType type = player.hasEffect(MobEffects.POISON) ? Hud.HeartType.POISIONED
                : withered ? Hud.HeartType.WITHERED : player.isFullyFrozen() ? Hud.HeartType.FROZEN : Hud.HeartType.NORMAL;
        boolean hardcore = player.level().getLevelData().isHardcore();
        int healthContainerCount = Mth.ceil(maxHealth / 2.0);
        int absorptionContainerCount = Mth.ceil(absorption / 2.0);
        int maxHealthHalvesCount = healthContainerCount * 2;
        for (int containerIndex = healthContainerCount + absorptionContainerCount - 1; containerIndex >= 0; containerIndex--) {
            int row = containerIndex / 10;
            int column = containerIndex % 10;
            int xo = xLeft + column * 8;
            int yo = yLineBase - row * healthRowHeight;
            if (currentHealth + absorption <= 4) {
                yo += this.random.nextInt(2);
            }
            if (containerIndex < healthContainerCount && containerIndex == heartOffsetIndex) {
                yo -= 2;
            }
            if (row == 0) {
                offsets[column] = yo - yLineBase;
            }
            heart(graphics, Hud.HeartType.CONTAINER, xo, yo, hardcore, blink, false);
            int halves = containerIndex * 2;
            if (containerIndex >= healthContainerCount) {
                int absorptionHalves = halves - maxHealthHalvesCount;
                if (absorptionHalves < absorption) {
                    heart(graphics, withered ? type : Hud.HeartType.ABSORBING, xo, yo, hardcore, false, absorptionHalves + 1 == absorption);
                }
            }
            if (blink && halves < oldHealth) {
                heart(graphics, type, xo, yo, hardcore, true, halves + 1 == oldHealth);
            }
            if (halves < currentHealth) {
                heart(graphics, type, xo, yo, hardcore, false, halves + 1 == currentHealth);
            }
        }
    }

    private static void heart(GuiGraphicsExtractor graphics, Hud.HeartType type, int x, int y, boolean hardcore, boolean blink, boolean half) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, type.getSprite(hardcore, half, blink), x, y, 9, 9);
    }

    /** The loop of TClientEvents.renderHealthbar: 8×8 hearts, color {@code iter} at u = 18 × iter (half: + 9). */
    private static void colored(GuiGraphicsExtractor graphics, int xLeft, int yLineBase, int hp, int[] offsets) {
        for (int iter = 0; iter < hp / 20; iter++) {
            int renderHearts = Math.min((hp - 20 * (iter + 1)) / 2, 10);
            for (int i = 0; i < renderHearts; i++) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, NEW_HEARTS, xLeft + 8 * i, yLineBase + offsets[i], 18 * iter, 0, 8, 8, 256, 256);
            }
            if (hp % 2 == 1 && renderHearts < 10) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, NEW_HEARTS, xLeft + 8 * renderHearts, yLineBase + offsets[renderHearts],
                        9 + 18 * iter, 0, 8, 8, 256, 256);
            }
        }
    }
}
