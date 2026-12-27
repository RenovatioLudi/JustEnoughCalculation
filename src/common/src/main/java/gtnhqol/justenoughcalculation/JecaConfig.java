package gtnhqol.justenoughcalculation;

import java.io.File;
import java.nio.file.Path;

import gtnhqol.justenoughcalculation.mc.Platform;

/**
 * Where JEC keeps its files. GTNH's config file is not ported: none of its options changes anything.
 */
public final class JecaConfig {

    private JecaConfig() {
    }

    public static File configDir() {
        return Platform.instance.configDir()
            .resolve("JustEnoughCalculation")
            .toFile();
    }

    public static File recordFile() {
        return new File(configDir(), "record.json");
    }

    public static File defaultFile() {
        return new File(configDir(), "default.json");
    }

    public static File dataDir() {
        return new File(configDir(), "data");
    }

    public static File getDataFile(String group) {
        String name = group == null ? "" : group.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        while (name.endsWith(".")) {
            name = name.substring(0, name.length() - 1).trim();
        }
        if (name.isEmpty()) {
            name = "group";
        }
        Path dir = dataDir().toPath().toAbsolutePath().normalize();
        Path file = dir.resolve(name + ".json").normalize();
        if (!file.startsWith(dir) || file.equals(dir) || !dir.equals(file.getParent())) {
            file = dir.resolve("group.json");
        }
        return file.toFile();
    }
}
