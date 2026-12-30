package com.donutprofit;

import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Gets your balance. With an API key it asks the DonutSMP API (exact);
 * without one it reads the sidebar (rounded, like "1.2M").
 * It never sends commands or chat messages.
 */
final class BalanceReader {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private int ticksSinceJoin;
    private long nextApiCall;
    private boolean waiting;

    String status = "Join DonutSMP to start tracking";

    static boolean onDonut(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        return server != null && server.ip.toLowerCase(Locale.ROOT).contains("donutsmp");
    }

    void onJoin() {
        ticksSinceJoin = 0;
        nextApiCall = 0;
    }

    /** Call after the API key changes. */
    void refresh() {
        nextApiCall = 0;
        status = "Waiting for a reading...";
    }

    void tick(Minecraft mc, Config config) {
        if (mc.player == null || mc.level == null || !onDonut(mc)) {
            status = "Join DonutSMP to start tracking";
            return;
        }
        // Wait 5 seconds after joining so the sidebar has loaded, then check once a second.
        if (++ticksSinceJoin < 100 || ticksSinceJoin % 20 != 0) return;

        if (config.apiKey.isEmpty()) {
            OptionalDouble balance = Money.fromSidebar(sidebarLines(mc));
            if (balance.isPresent()) {
                apply(mc, config, balance.getAsDouble(), "sidebar");
            } else {
                status = "Can't find money on the sidebar";
            }
        } else if (!waiting && System.currentTimeMillis() >= nextApiCall) {
            askApi(mc, config);
        }
    }

    private void apply(Minecraft mc, Config config, double balance, String source) {
        Tracker t = config.tracker;
        String before = t.day + t.account + t.source + t.last;
        t.update(balance, source, mc.getUser().getName(), Config.today());
        if (!before.equals(t.day + t.account + t.source + t.last)) config.save();
        String shown = Money.format(balance, source.equals("sidebar")).substring(1);
        status = "Balance " + shown + " (from " + (source.equals("api") ? "API" : "sidebar") + ")";
    }

    private void askApi(Minecraft mc, Config config) {
        String key = config.apiKey;
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(
                            URI.create("https://api.donutsmp.net/v1/stats/" + mc.getUser().getName()))
                    .header("Authorization", "Bearer " + key)
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
        } catch (IllegalArgumentException e) {
            status = "API: that key or name is not valid";
            nextApiCall = System.currentTimeMillis() + 10_000;
            return;
        }
        waiting = true;
        nextApiCall = System.currentTimeMillis() + 10_000;
        http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .whenComplete((response, error) -> mc.execute(() -> {
                    waiting = false;
                    // The key may have changed, or you may have left, while we waited.
                    if (!key.equals(config.apiKey) || !onDonut(mc)) return;
                    handle(mc, config, response, error);
                }));
    }

    private void handle(Minecraft mc, Config config, HttpResponse<String> response, Throwable error) {
        if (error != null) {
            status = "API: could not connect";
            return;
        }
        if (response.statusCode() != 200) {
            status = response.statusCode() == 401
                    ? "API: key rejected, run /api again"
                    : "API: error " + response.statusCode();
            return;
        }
        try {
            String money = JsonParser.parseString(response.body()).getAsJsonObject()
                    .getAsJsonObject("result").get("money").getAsString();
            OptionalDouble balance = Money.parse(money);
            if (balance.isPresent()) {
                apply(mc, config, balance.getAsDouble(), "api");
            } else {
                status = "API: unexpected reply";
            }
        } catch (RuntimeException e) {
            status = "API: unexpected reply";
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
