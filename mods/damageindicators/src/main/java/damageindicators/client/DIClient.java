package damageindicators.client;

import com.mojang.blaze3d.platform.InputConstants;
import damageindicators.DamageIndicatorsMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** ClientProxy / DITicker: key, client tick and the two HUD parts (portrait and pop-off numbers). */
public final class DIClient {
    /** KeyBindingReposition: '.' (key 52 of LWJGL 2) opens the settings with the portrait to drag around. */
    public static final KeyMapping REPOSITION = new KeyMapping("key.damageindicatorsmod.reposition",
            InputConstants.KEY_PERIOD, KeyMapping.Category.MISC);

    /** The effects the server last sent for each entity (DIEntityWatcher), counted down between packets. */
    private static final Map<Integer, List<damageindicators.DINetwork.Effect>> EFFECTS = new HashMap<>();

    private DIClient() {
    }

    public static void acceptEffects(damageindicators.DINetwork.Sync sync) {
        EFFECTS.clear();
        for (damageindicators.DINetwork.Entry entry : sync.entries()) {
            EFFECTS.put(entry.entityId(), entry.effects());
        }
    }

    static List<damageindicators.DINetwork.Effect> effects(int entityId) {
        return EFFECTS.getOrDefault(entityId, List.of());
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> e.register(REPOSITION));
        modBus.addListener(RegisterGuiLayersEvent.class, e -> {
            e.registerAbove(VanillaGuiLayers.HOTBAR, Identifier.fromNamespaceAndPath(DamageIndicatorsMod.MOD_ID, "portrait"), Portrait::render);
            e.registerAbove(VanillaGuiLayers.HOTBAR, Identifier.fromNamespaceAndPath(DamageIndicatorsMod.MOD_ID, "popoffs"), Popoffs::render);
        });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, DIClient::tick);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            Popoffs.clear();
            Portrait.clear();
            EFFECTS.clear();
            return;
        }
        countDownEffects();
        while (REPOSITION.consumeClick()) {
            if (mc.gui.screen() == null) {
                mc.gui.setScreen(new RepositionScreen());
            }
        }
        Popoffs.tick(mc);
    }

    /** One tick off every duration, so the countdown runs on between two packets. */
    private static void countDownEffects() {
        for (Map.Entry<Integer, List<damageindicators.DINetwork.Effect>> entry : EFFECTS.entrySet()) {
            entry.setValue(entry.getValue().stream()
                    .map(e -> e.duration() <= 0 ? e : new damageindicators.DINetwork.Effect(e.effect(), e.duration() - 1))
                    .filter(e -> e.duration() != 0)
                    .toList());
        }
    }
}
