package com.donutprofit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Counts your profit, either from the money messages (default) or from the
 * sidebar balance. It never sends commands or chat messages.
 */
final class BalanceReader {
    private int ticksSinceJoin;
    private double lastAmount;
    private long lastTime;
    private boolean lastWasActionBar;
    /** Orders you placed whose price has not been read yet. */
    private final List<Orders.Order> unpriced = new ArrayList<>();

    String status = "Join DonutSMP to start counting";
    /** Newest message with a $ in it that was not understood. */
    String notCounted = "";

    static boolean onDonut(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        return server != null && server.ip.toLowerCase(Locale.ROOT).contains("donutsmp");
    }

    void onJoin() {
        ticksSinceJoin = 0;
    }

    /** Call after switching between messages and sidebar. */
    void modeChanged(Config config) {
        config.tracker.freeze(); // keep the profit, forget the old balance
        ticksSinceJoin = 100;
        status = config.useSidebar ? "Waiting for the sidebar..." : "Waiting for money messages...";
    }

    /** A chat line or a message above the hotbar. */
    void onMessage(Minecraft mc, Config config, String text, boolean actionBar) {
        if (config.useSidebar || mc.player == null || !onDonut(mc)) return;
        for (String line : text.split("\n")) {
            Orders.Order order = Orders.placed(line);
            if (order != null) {
                unpriced.add(order);
                status = "Open Your Orders to count it";
                // Only you can see this; nothing is sent to the server.
                mc.player.displayClientMessage(Component.literal(
                        "[Profit] Open Your Orders to count that order"), false);
                continue;
            }
            OptionalDouble amount = Messages.parse(line);
            if (amount.isPresent()) {
                count(mc, config, amount.getAsDouble(), actionBar);
            } else if (line.contains("$") || line.toLowerCase(Locale.ROOT).contains("deliver")) {
                notCounted = line.replaceAll("\u00a7.", "").trim();
            }
        }
    }

    private void count(Minecraft mc, Config config, double amount, boolean actionBar) {
        long now = System.currentTimeMillis();
        // The same sale can show in chat and above the hotbar, and hotbar text is often re-sent.
        boolean repeat = amount == lastAmount && now - lastTime < 1500 && (actionBar || lastWasActionBar);
        lastAmount = amount;
        lastTime = now;
        lastWasActionBar = actionBar;
        if (repeat) return;

        config.tracker.add(amount, mc.getUser().getName(), Config.today());
        config.save();
        status = "Counted " + Money.format(amount, false);
    }

    void tick(Minecraft mc, Config config) {
        if (mc.player == null || mc.level == null || !onDonut(mc)) {
            status = "Join DonutSMP to start counting";
            return;
        }
        if (!config.useSidebar) {
            if (!unpriced.isEmpty()) readYourOrders(mc, config);
            if (status.startsWith("Join")) status = "Waiting for money messages...";
            return;
        }
        // Wait 5 seconds after joining so the sidebar has loaded, then check once a second.
        if (++ticksSinceJoin < 100 || ticksSinceJoin % 20 != 0) return;

        OptionalDouble balance = Money.fromSidebar(sidebarLines(mc));
        if (balance.isEmpty()) {
            status = "Can't find money on the sidebar";
            return;
        }
        Tracker t = config.tracker;
        String before = t.day + t.account + t.source + t.last;
        t.update(balance.getAsDouble(), "sidebar", mc.getUser().getName(), Config.today());
        if (!before.equals(t.day + t.account + t.source + t.last)) config.save();
        String shown = Money.format(balance.getAsDouble(), true).substring(1);
        status = balance.getAsDouble() >= 1e6 ? "Sidebar " + shown + ": rounded, use Messages"
                : "Sidebar: " + shown;
    }

    /** Looks for new orders' prices while the "Your Orders" menu is open. */
    private void readYourOrders(Minecraft mc, Config config) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen)) return;
        if (!Money.plain(screen.getTitle().getString()).contains("your orders")) return;
        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            List<String> lines = new ArrayList<>();
            lines.add(stack.getHoverName().getString());
            ItemLore lore = stack.get(DataComponents.LORE);
            if (lore == null) continue;
            for (Component line : lore.lines()) lines.add(line.getString());

            for (int i = 0; i < unpriced.size(); i++) {
                OptionalDouble cost = Orders.cost(unpriced.get(i), lines);
                if (cost.isEmpty()) continue;
                unpriced.remove(i);
                config.tracker.add(-cost.getAsDouble(), mc.getUser().getName(), Config.today());
                config.save();
                status = "Counted order " + Money.format(-cost.getAsDouble(), true);
                break;
            }
        }
    }

    private static List<String> sidebarLines(Minecraft mc) {
        Scoreboard board = mc.level.getScoreboard();
        Objective objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        List<String> lines = new ArrayList<>();
        if (objective == null) return lines;
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            if (entry.isHidden()) continue;
            PlayerTeam team = board.getPlayersTeam(entry.owner());
            lines.add(PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString());
        }
        return lines;
    }
}
