package me.chatcards;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class Config {
    public Set<String> enabled = new HashSet<>();
    public boolean left = false, light = false;
    public int seconds = 15, maxCards = 3;

    public static Config get = new Config();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("chatcards.json");

    static void load() {
        try {
            Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
            if (c != null) get = c;
        } catch (Exception ignored) { }
    }

    static void save() {
        try { Files.writeString(FILE, new Gson().toJson(get)); } catch (Exception e) { e.printStackTrace(); }
    }

    // monochrome palette
    private static boolean whitePaper;
    static void theme() { whitePaper = get.light; }
    static int bg() { return whitePaper ? 0xF0F2F2F2 : 0xF00C0C0C; }
    static int fg() { return whitePaper ? 0xFF0C0C0C : 0xFFF2F2F2; }
    static int dim() { return 0xFF808080; }
}
