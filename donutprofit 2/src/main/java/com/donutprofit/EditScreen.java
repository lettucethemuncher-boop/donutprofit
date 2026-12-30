package com.donutprofit;

import java.util.OptionalDouble;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The edit menu. Buttons are on the right; drag the box to move it. */
final class EditScreen extends Screen {
    private static final float[] SIZES = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f};
    private static final int COLUMN = 200;
    private static final int HALF = 98;

    private final Config config;
    private final BalanceReader reader;
    private EditBox profitBox;
    private String note = "Drag the box to move it";
    private boolean dragging;
    private double grabX;
    private double grabY;

    EditScreen(Config config, BalanceReader reader) {
        super(Component.literal("Profit of the Day"));
        this.config = config;
        this.reader = reader;
    }

    @Override
    protected void init() {
        int left = width - COLUMN - 4;
        int right = left + HALF + 4;

        EditBox titleBox = new EditBox(font, left, row(0), COLUMN, 20, Component.literal("Title"));
        titleBox.setMaxLength(32);
        titleBox.setValue(config.title);
        titleBox.setResponder(text -> config.title = text);
        addRenderableWidget(titleBox);

        button(left, 1, HALF, () -> "Box: " + onOff(config.showBox), () -> config.showBox = !config.showBox);
        button(right, 1, HALF, () -> "Use: " + (config.useSidebar ? "Sidebar" : "Messages"), () -> {
            config.useSidebar = !config.useSidebar;
            reader.modeChanged(config);
        });

        button(left, 2, HALF, () -> "Size: " + config.scale + "x", this::nextSize);
        button(right, 2, HALF, () -> "Numbers: " + (config.shortNumbers ? "Short" : "Full"),
                () -> config.shortNumbers = !config.shortNumbers);

        button(left, 3, HALF, () -> "Color: " + Panel.pick(Panel.BOX, config.boxColor).name(),
                () -> config.boxColor++);
        button(right, 3, HALF, () -> "Border: " + Panel.pick(Panel.BORDER, config.borderColor).name(),
                () -> config.borderColor++);

        button(left, 4, HALF, () -> "Title: " + Panel.pick(Panel.TITLE, config.titleColor).name(),
                () -> config.titleColor++);
        button(right, 4, HALF, () -> "Profit: " + Panel.pick(Panel.VALUE, config.valueColor).name(),
                () -> config.valueColor++);

        button(left, 5, HALF, () -> "Sparkles: " + onOff(config.sparkles),
                () -> config.sparkles = !config.sparkles);
        button(right, 5, HALF, () -> "Reset position", () -> {
            config.x = 8;
            config.y = 8;
        });

        profitBox = new EditBox(font, left, row(6), HALF, 20, Component.literal("Profit"));
        profitBox.setMaxLength(20);
        profitBox.setHint(Component.literal("19 or -2.5k"));
        addRenderableWidget(profitBox);
        button(right, 6, HALF, () -> "Set profit", this::setProfit);

        button(left, 7, HALF, () -> "Reset today", () -> config.tracker.reset(Config.today()));
        button(right, 7, HALF, () -> "Done", this::onClose);
    }

    private static int row(int index) {
        return 4 + index * 22;
    }

    private static String onOff(boolean on) {
        return on ? "On" : "Off";
    }

    private void button(int x, int row, int w, Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), pressed -> {
            action.run();
            pressed.setMessage(Component.literal(label.get()));
            config.save();
        }).bounds(x, row(row), w, 20).build());
    }

    private void nextSize() {
        for (float size : SIZES) {
            if (size > config.scale) {
                config.scale = size;
                return;
            }
        }
        config.scale = SIZES[0];
    }

    private void setProfit() {
        OptionalDouble typed = Money.parse(profitBox.getValue());
        if (typed.isPresent()) {
            config.tracker.set(typed.getAsDouble(), Config.today());
            note = "Profit updated";
        } else {
            note = "Type a number like 19 or -2.5k";
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x70000000); // light dim, no blur, so you see the real colors
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int left = width - COLUMN - 4;
        g.drawString(font, reader.status, left, row(8) + 2, 0xFFAAAAAA, true);
        g.drawString(font, note, left, row(8) + 13, 0xFFFFFF55, true);
        if (!reader.notCounted.isEmpty()) {
            // Shown so you can screenshot a money message the mod does not know yet.
            g.drawString(font, "Not counted:", left, row(9) + 4, 0xFFFF5555, true);
            String first = font.plainSubstrByWidth(reader.notCounted, COLUMN);
            g.drawString(font, first, left, row(9) + 15, 0xFFFFFFFF, true);
            String rest = font.plainSubstrByWidth(reader.notCounted.substring(first.length()), COLUMN);
            g.drawString(font, rest, left, row(9) + 26, 0xFFFFFFFF, true);
        }
        Panel.draw(g, font, config);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        Panel.Bounds box = Panel.bounds(font, config, width, height);
        if (event.button() == 0 && box.contains(event.x(), event.y())) {
            dragging = true;
            grabX = event.x() - box.x();
            grabY = event.y() - box.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!dragging) return super.mouseDragged(event, dragX, dragY);
        Panel.Bounds box = Panel.bounds(font, config, width, height);
        config.x = (int) Math.max(0, Math.min(event.x() - grabX, width - box.width()));
        config.y = (int) Math.max(0, Math.min(event.y() - grabY, height - box.height()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) {
            dragging = false;
            config.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
