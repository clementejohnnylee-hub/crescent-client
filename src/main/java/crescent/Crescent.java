package crescent;

import java.util.ArrayDeque;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class Crescent implements ClientModInitializer {
    private static final int TEXT = 0xFFC8D2F0;
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasDown;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("crescent", "hud"),
                (g, delta) -> drawHud(g));

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((s, g, mouseX, mouseY, delta) -> {
                    drawMoon(g, 6, 6);
                    g.drawString(client.font, "Crescent Client 1.0", 30, 12, TEXT, true);
                });
            }
        });
    }

    private void drawMoon(GuiGraphics g, int left, int top) {
        for (int x = 0; x < 18; x++) {
            for (int y = 0; y < 18; y++) {
                double dx = x - 8.5, dy = y - 8.5;
                double cx = x - 13.5, cy = y - 5.5;
                if (dx * dx + dy * dy <= 81 && cx * cx + cy * cy > 56) {
                    g.fill(left + x, top + y, left + x + 1, top + y + 1, TEXT);
                }
            }
        }
    }

    private void drawHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        long now = System.currentTimeMillis();
        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasDown) clicks.add(now);
        wasDown = down;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();

        g.drawString(mc.font, "FPS: " + mc.getFps(), 4, 4, TEXT, true);
        g.drawString(mc.font, "CPS: " + clicks.size(), 4, 15, TEXT, true);
        g.drawString(mc.font, "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                + " " + mc.player.getBlockZ(), 4, 26, TEXT, true);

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
        g.fill(x, y, x + w, y + 20, key.isDown() ? 0xCC4A64C8 : 0x88101428);
        g.drawString(mc.font, label, x + (w - mc.font.width(label)) / 2, y + 6, TEXT, true);
    }
}
