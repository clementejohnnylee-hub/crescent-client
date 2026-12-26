package crescent;

import java.util.ArrayDeque;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class Crescent implements ClientModInitializer {
    private static final int TEXT = 0xFFC8D2F0;
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasDown;
    private static final Style SMOOTH = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("crescent", "smooth")));

    private static Component smooth(String s) {
        return Component.literal(s).withStyle(SMOOTH);
    }

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("crescent", "hud"),
                (g, delta) -> drawHud(g));

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((s, g, mouseX, mouseY, delta) -> {
                    drawMoon(g, 6, 6);
                    g.drawString(client.font, smooth("Crescent Client 1.0"), 30, 11, TEXT, true);
                });
            }
        });
    }

    // Shapes are drawn in real screen pixels with soft edges, so they don't look blocky.
    private void drawMoon(GuiGraphics g, int left, int top) {
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        int size = Math.round(18 * scale);
        g.pose().pushMatrix();
        g.pose().scale(1 / scale, 1 / scale);
        int ox = Math.round(left * scale), oy = Math.round(top * scale);
        for (int y = 0; y < size; y++) {
            int start = 0, last = 0;
            for (int x = 0; x <= size; x++) {
                int alpha = 0;
                if (x < size) {
                    double px = (x + 0.5) * 18 / size, py = (y + 0.5) * 18 / size;
                    double outer = (9 - Math.hypot(px - 9, py - 9)) * scale + 0.5;
                    double inner = (Math.hypot(px - 14, py - 6) - 7.5) * scale + 0.5;
                    alpha = (int) (255 * Math.max(0, Math.min(1, Math.min(outer, inner))));
                }
                if (alpha != last) {
                    if (last > 0) g.fill(ox + start, oy + y, ox + x, oy + y + 1, (last << 24) | (TEXT & 0xFFFFFF));
                    start = x;
                    last = alpha;
                }
            }
        }
        g.pose().popMatrix();
    }

    private void roundedRect(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        int px = Math.round(x * scale), py = Math.round(y * scale);
        int pw = Math.round(w * scale), ph = Math.round(h * scale);
        int r = Math.round(radius * scale);
        int alpha = color >>> 24, rgb = color & 0xFFFFFF;
        g.pose().pushMatrix();
        g.pose().scale(1 / scale, 1 / scale);
        g.fill(px, py + r, px + pw, py + ph - r, color);
        for (int row = 0; row < r; row++) {
            double dy = r - row - 0.5;
            double inset = r - Math.sqrt(r * r - dy * dy);
            int whole = (int) Math.ceil(inset);
            int edge = (int) (alpha * (whole - inset));
            for (int line : new int[] {py + row, py + ph - 1 - row}) {
                g.fill(px + whole, line, px + pw - whole, line + 1, color);
                if (edge > 0) {
                    g.fill(px + whole - 1, line, px + whole, line + 1, (edge << 24) | rgb);
                    g.fill(px + pw - whole, line, px + pw - whole + 1, line + 1, (edge << 24) | rgb);
                }
            }
        }
        g.pose().popMatrix();
    }

    private void drawHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        long now = System.currentTimeMillis();
        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasDown) clicks.add(now);
        wasDown = down;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();

        g.drawString(mc.font, smooth("FPS: " + mc.getFps()), 4, 4, TEXT, true);
        g.drawString(mc.font, smooth("CPS: " + clicks.size()), 4, 15, TEXT, true);
        g.drawString(mc.font, smooth("XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                + " " + mc.player.getBlockZ()), 4, 26, TEXT, true);

        key(g, mc, "W", mc.options.keyUp, 26, 40, 20);
        key(g, mc, "A", mc.options.keyLeft, 4, 62, 20);
        key(g, mc, "S", mc.options.keyDown, 26, 62, 20);
        key(g, mc, "D", mc.options.keyRight, 48, 62, 20);
        key(g, mc, "SPACE", mc.options.keyJump, 4, 84, 64);

        int y = 108;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot slot : slots) {
            ItemStack item = mc.player.getItemBySlot(slot);
            if (item.isEmpty()) continue;
            g.renderItem(item, 4, y);
            g.renderItemDecorations(mc.font, item, 4, y);
            y += 18;
        }
    }

    private void key(GuiGraphics g, Minecraft mc, String label, KeyMapping key, int x, int y, int w) {
        roundedRect(g, x, y, w, 20, 5, key.isDown() ? 0xCC4A64C8 : 0x88101428);
        Component text = smooth(label);
        g.drawString(mc.font, text, x + (w - mc.font.width(text)) / 2, y + 5, TEXT, true);
    }
}
