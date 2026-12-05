package potrefill;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public enum Priority { ANY, STRONG, LONG }

    public static class Preset {
        // Potion family such as "minecraft:healing"; empty string means none
        public String[] types = {"", "", "", "", "", "", "", "", ""};
        public boolean[] on = {true, true, true, true, true, true, true, true, true};
    }

    public boolean enabled = true;
    public boolean hud = true;
    public boolean lowWarning = true;
    public int lowThreshold = 2;
    public int delayTicks = 4;
    public Priority priority = Priority.STRONG;
    public int active = 0;
    public Preset[] presets = defaults();

    public Preset preset() {
        return presets[active];
    }

    private static Preset[] defaults() {
        Preset[] result = {new Preset(), new Preset(), new Preset()};
        for (int i = 2; i <= 6; i++) result[0].types[i] = "minecraft:healing";
        result[0].types[7] = "minecraft:strength";
        result[0].types[8] = "minecraft:swiftness";
        return result;
    }

    public Config copy() {
        return GSON.fromJson(GSON.toJson(this), Config.class);
    }

    private boolean valid() {
        if (presets == null || presets.length != 3 || priority == null || active < 0 || active > 2) return false;
        for (Preset p : presets) {
            if (p == null || p.types == null || p.types.length != 9 || p.on == null || p.on.length != 9) return false;
            for (String type : p.types) if (type == null) return false;
        }
        return true;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("potrefill2.json");
    }

    public static Config load() {
        try {
            if (Files.exists(path())) {
                Config loaded = GSON.fromJson(Files.readString(path()), Config.class);
                if (loaded != null && loaded.valid()) return loaded;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[potrefill] Could not load config: " + e.getMessage());
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[potrefill] Could not save config: " + e.getMessage());
        }
    }
}
