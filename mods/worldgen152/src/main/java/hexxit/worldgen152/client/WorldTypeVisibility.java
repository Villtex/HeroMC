package hexxit.worldgen152.client;

import hexxit.worldgen152.HexxitWorldType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

import java.lang.reflect.Field;

/**
 * Teil 27k: items of a namespace that belongs to the other world type ({@link HexxitWorldType#exclusiveNamespace}) leave
 * every creative tab; a tab left empty is not shown. The vanilla cache of the tab contents only knows feature flags,
 * permissions and registries, so a change of the world type throws it away and the creative screen builds the tabs
 * again the next time it opens.
 */
public final class WorldTypeVisibility {
    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    private WorldTypeVisibility() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, BuildCreativeModeTabContentsEvent.class, event ->
                event.removeIf(stack -> HexxitWorldType.hiddenOnClient(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace()),
                        CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));
        HexxitWorldType.onClientChange(legacy -> Minecraft.getInstance().execute(WorldTypeVisibility::invalidateTabs));
    }

    private static void invalidateTabs() {
        try {
            for (Field field : CreativeModeTabs.class.getDeclaredFields()) {
                if (field.getType() == CreativeModeTab.ItemDisplayParameters.class && java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    field.set(null, null);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Could not reset the creative tab contents after a world type change", e);
        }
    }
}
