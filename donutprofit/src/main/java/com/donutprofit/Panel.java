package com.donutprofit;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Draws the "Profit of the day" box with the normal Minecraft font. */
final class Panel {
    record Choice(String name, int color) {}

    record Bounds(int x, int y, int width, int height) {
        boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    static final Choice[] BOX = {
        new Choice("Purple", 0xF0595787), new Choice("Dark", 0xF0202024), new Choice("Blue", 0xF0283C78),
        new Choice("Green", 0xF0285038), new Choice("Red", 0xF0702830), new Choice("Clear", 0x60000000)
    };
    static final Choice[] BORDER = {
        new Choice("Gold", 0xFFE3A93B), new Choice("White", 0xFFE8E8E8), new Choice("Aqua", 0xFF55FFFF),
        new Choice("Pink", 0xFFFF77DD), new Choice("None", 0x00000000)
    };
    static final Choice[] TITLE = {
        new Choice("Gold", 0xFFFFD24A), new Choice("White", 0xFFFFFFFF), new Choice("Aqua", 0xFF55FFFF),
        new Choice("Pink", 0xFFFF77DD)
    };
    static final Choice[] VALUE = {
        new Choice("Green", 0xFF55FF55), new Choice("Gold", 0xFFFFAA00), new Choice("Aqua", 0xFF55FFFF),
        new Choice("White", 0xFFFFFFFF), new Choice("Pink", 0xFFFF77DD)
    };
    private static final int LOSS = 0xFFFF5555;
    private static final int HEIGHT = 40;

    private Panel() {}

    static Choice pick(Choice[] choices, int index) {
        return choices[Math.floorMod(index, choices.length)];
    }

    private static String value(Config config) {
        config.tracker.checkDay(Config.today());
        return Money.format(config.tracker.profit(), config.shortNumbers);
    }

    private static int baseWidth(Font font, Config config, String value) {
        return Math.max(110, Math.max(font.width(config.title) + 30, font.width(value) * 2 + 28));
    }

    /** Where the box is on screen, kept inside the edges. */
    static Bounds bounds(Font font, Config config, int screenWidth, int screenHeight) {
        int width = Math.round(baseWidth(font, config, value(config)) * config.scale);
        int height = Math.round(HEIGHT * config.scale);
        int x = Math.max(0, Math.min(config.x, screenWidth - width));
        int y = Math.max(0, Math.min(config.y, screenHeight - height));
        return new Bounds(x, y, width, height);
    }

    static void draw(GuiGraphics g, Font font, Config config) {
        String value = value(config);
        int w = baseWidth(font, config, value);
        int h = HEIGHT;
        Bounds at = bounds(font, config, g.guiWidth(), g.guiHeight());

        g.pose().pushMatrix();
        g.pose().translate((float) at.x(), (float) at.y());
        g.pose().scale(config.scale, config.scale);

        g.fill(1, 1, w - 1, h - 1, pick(BOX, config.boxColor).color());

        int border = pick(BORDER, config.borderColor).color();
        g.fill(2, 0, w - 2, 2, border);             // thick top edge
        g.fill(1, 1, 2, 2, border);
        g.fill(w - 2, 1, w - 1, 2, border);
        g.fill(0, 2, 1, h - 2, border);             // left
        g.fill(w - 1, 2, w, h - 2, border);         // right
        g.fill(1, h - 2, 2, h - 1, border);
        g.fill(w - 2, h - 2, w - 1, h - 1, border);
        g.fill(2, h - 1, w - 2, h, border);         // bottom

        g.drawString(font, config.title, 8, 7, pick(TITLE, config.titleColor).color(), true);

        int color = config.tracker.profit() <= -0.5 ? LOSS : pick(VALUE, config.valueColor).color();
        g.pose().pushMatrix();
        g.pose().translate(8.0f, 20.0f);
        g.pose().scale(2.0f, 2.0f);
        g.drawString(font, value, 0, 0, color, true);
        g.pose().popMatrix();

        if (config.sparkles) {
            long now = System.currentTimeMillis();
            sparkle(g, w - 12, 14, 3, 0xFFD83A, now, 0);
            sparkle(g, w - 6, 8, 1, 0xD8D0FF, now, 500);
            sparkle(g, w - 17, 25, 1, 0xFFFFFF, now, 1000);
        }
        g.pose().popMatrix();
    }

    /** A little twinkling plus sign. */
    private static void sparkle(GuiGraphics g, int cx, int cy, int arm, int rgb, long now, long offset) {
        double wave = Math.sin((now + offset) % 1500 / 1500.0 * Math.PI * 2);
        int color = ((int) (185 + 70 * wave) << 24) | rgb;
        g.fill(cx - arm, cy, cx + arm + 1, cy + 1, color);
        g.fill(cx, cy - arm, cx + 1, cy, color);
        g.fill(cx, cy + 1, cx + 1, cy + arm + 1, color);
        if (arm > 1) g.fill(cx - 1, cy - 1, cx + 2, cy + 2, color);
    }
}
