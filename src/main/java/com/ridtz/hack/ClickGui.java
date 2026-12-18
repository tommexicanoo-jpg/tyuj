package com.ridtz.hack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ClickGui extends Screen {
    private static final int PINK_DARK = 0xFFFF5C9E;
    private static final int PINK_MID = 0xFFFF9CC4;
    private static final int PINK_BORDER = 0xFFFF7FB0;
    private static final int BODY = 0xFFFFEAF3;
    private static final int ROW_OFF = 0xFFFFD6E7;
    private static final int ROW_HOVER = 0xFFFFC2DB;
    private static final int TEXT_DARK = 0xFF8A2A58;

    private double mouseXPos = -1, mouseYPos = -1;
    private boolean pendingClick = false;
    private double clickX, clickY;

    public ClickGui() {
        super(Component.literal("RIDTZHACK"));
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseXPos = x;
        mouseYPos = y;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            clickX = event.x();
            clickY = event.y();
            mouseXPos = clickX;
            mouseYPos = clickY;
            pendingClick = true;
        }
        return true;
    }

    // Dos firmas para que funcione aunque Mojang cambie los parametros
    public void extractRenderState(GuiGraphicsExtractor g) {
        draw(g);
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        draw(g);
    }

    private static void round(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1 + 1, y1, x2 - 1, y2, c);
        g.fill(x1, y1 + 1, x2, y2 - 1, c);
    }

    private void center(GuiGraphicsExtractor g, Minecraft mc, String s, int cx, int y, int color, boolean shadow) {
        g.text(mc.font, s, cx - mc.font.width(s) / 2, y, color, shadow);
    }

    private void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        int mx = (int) mouseXPos, my = (int) mouseYPos;

        // fondo
        g.fill(0, 0, this.width, this.height, 0x66FF8FBF);

        int n = Hacks.ALL.size();
        int rowH = 24;
        int pw = 240;
        int ph = 40 + n * rowH + 30;
        int px = (this.width - pw) / 2;
        int py = (this.height - ph) / 2;
        int mid = px + pw / 2;

        // sombra, borde, cuerpo
        round(g, px + 3, py + 3, px + pw + 3, py + ph + 3, 0x55000000);
        round(g, px - 2, py - 2, px + pw + 2, py + ph + 2, PINK_BORDER);
        round(g, px, py, px + pw, py + ph, BODY);

        // header
        round(g, px, py, px + pw, py + 32, PINK_DARK);
        g.fill(px + 2, py + 30, px + pw - 2, py + 32, PINK_MID);
        center(g, mc, "\u2665 RIDTZHACK \u2665", mid, py + 8, 0xFFFFFFFF, true);
        center(g, mc, "cute client \u2022 26.4.1", mid, py + 20, 0xFFFFE3EF, false);

        Hack hovered = null;
        for (int i = 0; i < n; i++) {
            Hack h = Hacks.ALL.get(i);
            int rx1 = px + 8, rx2 = px + pw - 8;
            int ry = py + 40 + i * rowH;
            int ry2 = ry + rowH - 4;
            boolean hov = mx >= rx1 && mx <= rx2 && my >= ry && my <= ry2;
            if (hov) hovered = h;

            if (pendingClick && clickX >= rx1 && clickX <= rx2 && clickY >= ry && clickY <= ry2) {
                h.toggle();
            }

            int bg = h.enabled ? PINK_DARK : (hov ? ROW_HOVER : ROW_OFF);
            int fg = h.enabled ? 0xFFFFFFFF : TEXT_DARK;
            round(g, rx1, ry, rx2, ry2, bg);
            g.text(mc.font, h.name, rx1 + 8, ry + 6, fg, h.enabled);

            // switch
            int tx = rx2 - 34, ty = ry + 4;
            round(g, tx, ty, tx + 26, ty + 12, h.enabled ? 0xFFFFFFFF : 0xFFE8A9C3);
            int kx = h.enabled ? tx + 15 : tx + 2;
            round(g, kx, ty + 2, kx + 9, ty + 10, h.enabled ? PINK_DARK : 0xFFFFFFFF);
        }
        pendingClick = false;

        // footer
        String foot = hovered != null ? hovered.desc : "Click para activar \u2665";
        center(g, mc, foot, mid, py + ph - 22, 0xFFB04C80, false);
        center(g, mc, "ESC para cerrar", mid, py + ph - 12, 0xFFE59ABB, false);
    }
}
