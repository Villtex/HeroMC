package damageindicators.client;

import com.mojang.blaze3d.platform.InputConstants;
import damageindicators.DamageIndicatorsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * RepositionGui (key '.'): switches for portrait, effects and pop-offs, the scale of the portrait in percent and the
 * portrait itself, drawn with the player, which follows the mouse while it is held down on it. The skin selection,
 * the advanced settings and the colour pickers of the original are not there (one skin; colours in the config file).
 */
final class RepositionScreen extends Screen {
    private static final String DRAG_ME = "<Drag Me>";
    private boolean mouseDown;
    private EditBox scale;
    private Checkbox potions;
    private int textWidth;

    RepositionScreen() {
        super(Component.literal("Damage Indicators"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.addRenderableWidget(checkbox("Enable Portrait", DamageIndicatorsMod.PORTRAIT.get(), cy - 84, (c, on) -> {
            DamageIndicatorsMod.PORTRAIT.set(on);
            this.potions.active = on;
        }));
        this.potions = this.addRenderableWidget(checkbox("Enable PotionEffects", DamageIndicatorsMod.POTIONS.get(), cy - 66,
                (c, on) -> DamageIndicatorsMod.POTIONS.set(on)));
        this.potions.active = DamageIndicatorsMod.PORTRAIT.get();
        this.addRenderableWidget(checkbox("Enable PopOffs", DamageIndicatorsMod.POPOFFS.get(), cy - 48, (c, on) -> DamageIndicatorsMod.POPOFFS.set(on)));
        this.addRenderableWidget(Button.builder(Component.literal("X"), b -> this.onClose()).bounds(this.width - 24, 4, 20, 20).build());
        this.textWidth = this.font.width("Gui Scale") + 8;
        this.scale = new EditBox(this.font, cx + 40 - this.textWidth / 2, cy - 24, 30, 12, Component.literal("Gui Scale"));
        this.scale.setMaxLength(3);
        this.scale.setBordered(false);
        this.scale.setValue(String.valueOf((int) Math.floor(DamageIndicatorsMod.GUI_SCALE.get() * 100.0)));
        this.scale.setResponder(s -> {
            String digits = s.replaceAll("[^0-9]", "");
            if (!digits.equals(s)) {
                // keyTyped took digits only; the cleaned value calls this responder again
                this.scale.setValue(digits);
                return;
            }
            int percent = s.isEmpty() ? 0 : Math.min(200, Integer.parseInt(s));
            // the config cannot go below 10 %; the original let a scale of 0 hide the portrait
            DamageIndicatorsMod.GUI_SCALE.set(Math.max(10, percent) / 100.0);
        });
        this.addRenderableWidget(this.scale);
    }

    private Checkbox checkbox(String label, boolean selected, int y, Checkbox.OnValueChange change) {
        int w = this.font.width(label) + Checkbox.getBoxSize(this.font) + 4;
        return Checkbox.builder(Component.literal(label), this.font).pos(this.width / 2 - w / 2, y).selected(selected).onValueChange(change).build();
    }

    private boolean overPortrait(double x, double y) {
        int lx = DamageIndicatorsMod.X_POS.get();
        int ly = DamageIndicatorsMod.Y_POS.get();
        return x >= lx - 1 && x <= lx + 137 && y >= ly - 1 && y <= ly + 52;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && DamageIndicatorsMod.PORTRAIT.get() && this.overPortrait(event.x(), event.y())) {
            this.mouseDown = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.mouseDown) {
            this.moveTo(event.x(), event.y());
            this.mouseDown = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.mouseDown) {
            this.moveTo(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    /** mouseMovedOrUp / drawScreen: the top left corner of the portrait follows the mouse. */
    private void moveTo(double x, double y) {
        DamageIndicatorsMod.X_POS.set(Math.max(0, (int) x));
        DamageIndicatorsMod.Y_POS.set(Math.max(0, (int) y));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (this.mouseDown) {
            this.moveTo(mouseX, mouseY);
        }
        Minecraft mc = Minecraft.getInstance();
        boolean portrait = DamageIndicatorsMod.PORTRAIT.get() && mc.player != null;
        if (portrait) {
            Portrait.draw(g, mc, mc.player);
        }
        int cx = this.width / 2;
        int cy = this.height / 2;
        // the frame around the scale field
        int fx = cx + 30 - this.textWidth / 2;
        int fy = cy - 30;
        g.fill(fx, fy, fx + 30, fy + 20, 0x77000000);
        g.fill(fx, fy, fx + 30, fy + 2, 0xAA101010);
        g.fill(fx, fy + 20, fx + 30, fy + 22, 0xAA101010);
        g.fill(fx, fy, fx + 2, fy + 22, 0xAA101010);
        g.fill(fx + 28, fy, fx + 30, fy + 22, 0xAA101010);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        g.text(this.font, "Gui Scale:", cx - (this.textWidth + this.scale.getWidth() + 8) / 2, cy - 24, 0xFFFFFFFF, true);
        g.text(this.font, "%", cx + 42 - this.textWidth / 2 - 6 + this.scale.getWidth(), cy - 24, 0xFFFFFFFF, true);
        if (portrait && !this.mouseDown && this.overPortrait(mouseX, mouseY)) {
            g.fill(mouseX, mouseY, mouseX + 60, mouseY + 20, 0x77000000);
            g.fill(mouseX, mouseY, mouseX + 60, mouseY + 2, 0xAA101010);
            g.fill(mouseX, mouseY + 20, mouseX + 60, mouseY + 22, 0xAA101010);
            g.fill(mouseX, mouseY, mouseX + 2, mouseY + 22, 0xAA101010);
            g.fill(mouseX + 58, mouseY, mouseX + 60, mouseY + 22, 0xAA101010);
            g.text(this.font, DRAG_ME, mouseX + 7, mouseY + 7, 0xAACCCCCC, false);
        }
    }

    /** onGuiClosed: DIConfig.overrideConfigAndSave. */
    @Override
    public void removed() {
        DamageIndicatorsMod.PORTRAIT.save();
        super.removed();
    }
}
