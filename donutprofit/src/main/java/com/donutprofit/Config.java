package com.donutprofit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import net.fabricmc.loader.api.FabricLoader;

/** Your settings, saved to config/donutprofit.json. */
final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    String title = "PROFIT OF THE DAY";
    boolean visible = true;
    boolean onlyDonut = true;
    boolean sparkles = true;
    boolean shortNumbers = false;
    float scale = 1.0f;
    int x = 8;
    int y = 8;
    int boxColor = 0;
    int borderColor = 0;
    int titleColor = 0;
    int valueColor = 0;
    String apiKey = "";
    Tracker tracker = new Tracker();

    static String today() {
        return LocalDate.now().toString();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("donutprofit.json");
    }

    static Config load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Config.class);
                if (c != null) {
                    if (c.tracker == null) c.tracker = new Tracker();
                    if (c.title == null) c.title = "PROFIT OF THE DAY";
                    if (c.apiKey == null) c.apiKey = "";
                    return c;
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[donutprofit] Could not read the config, using defaults: " + e);
        }
        return new Config();
    }

    void save() {
        try {
            Files.writeString(file(), GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[donutprofit] Could not save the config: " + e);
        }
    }
}
