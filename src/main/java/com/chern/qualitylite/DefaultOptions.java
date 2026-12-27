package com.chern.qualitylite;

import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Default configs (idea of Default Options and Configured Defaults). The folder config/defaultoptions holds files that count as
 * the defaults of the pack: they are put in place of the originals on the first launch, they replace a file that is missing or
 * broken, and options.txt there gives the default keys of the controls screen (the "Reset" buttons).
 * This runs very early (from the mixin plugin), before other mods read their configs, so it has to be free of game classes.
 */
public final class DefaultOptions {
    private static final Logger LOGGER = LogManager.getLogger("qualitylite/defaults");
    /** Files in the root of the folder that belong to the game folder, not to config/. */
    private static final Set<String> GAME_FILES = Set.of("options.txt", "servers.dat", "optionsof.txt", "optionsshaders.txt");
    private static final String SETTINGS = "defaultoptions.properties";
    private static Map<String, String> keys;

    private static final String SETTINGS_TEXT = """
            # Settings of the default configs of Quality Lite (read very early, so they are not in qualitylite.toml).
            # Files in this folder are the defaults of the pack:
            #   options.txt, servers.dat, optionsof.txt, optionsshaders.txt   -> the game folder
            #   gamedir/<path>                                                -> <game folder>/<path>
            #   any other file or folder                                      -> config/<path>
            # options.txt also sets the default keys: the "Reset" buttons of the controls screen go back to the keys written there.

            # First launch (nothing is recorded in .qualitylite/defaults.properties yet): the files replace the originals.
            # false: only a file that is missing is put in place.
            overwrite_on_first_launch=true

            # A config (toml, json) that cannot be read is replaced by the default (the broken file is kept as .broken).
            repair_broken_configs=true

            # After a crash of the game (a newer file in crash-reports than the last start) all the defaults replace the originals again.
            reset_on_crash=false
            """;

    public static void apply() {
        try {
            Path game = FMLPaths.GAMEDIR.get();
            Path config = FMLPaths.CONFIGDIR.get();
            Path dir = config.resolve("defaultoptions");
            if (!Files.isDirectory(dir)) {
                Files.createDirectories(dir);
            }
            Path settingsFile = dir.resolve(SETTINGS);
            if (!Files.exists(settingsFile)) Files.writeString(settingsFile, SETTINGS_TEXT, StandardCharsets.UTF_8);
            Properties settings = load(settingsFile);
            boolean overwrite = flag(settings, "overwrite_on_first_launch", true);
            boolean repair = flag(settings, "repair_broken_configs", true);
            boolean onCrash = flag(settings, "reset_on_crash", false);

            Path stateFile = game.resolve(".qualitylite").resolve("defaults.properties");
            boolean firstRun = !Files.exists(stateFile);
            Properties state = firstRun ? new Properties() : load(stateFile);
            long lastStart = 0;
            try { lastStart = Long.parseLong(state.getProperty("lastStart", "0")); } catch (NumberFormatException ignored) {}
            boolean crashed = onCrash && !firstRun && crashedSince(game, lastStart);
            if (crashed) LOGGER.info("The game crashed last time: the default configs are put back");

            int copied = 0;
            for (Map.Entry<String, Path> entry : collect(dir, game, config).entrySet()) {
                String rel = entry.getKey();
                Path source = dir.resolve(rel), target = entry.getValue();
                boolean exists = Files.exists(target);
                boolean put = !exists || ((firstRun && overwrite) || crashed);
                boolean broken = false;
                if (!put && repair && isBroken(target)) {
                    put = true;
                    broken = true;
                }
                if (put) {
                    try {
                        Files.createDirectories(target.getParent());
                        if (broken) Files.copy(target, target.resolveSibling(target.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
                        copied++;
                        LOGGER.info("Default {} -> {}{}", rel, game.relativize(target), broken ? " (the original could not be read)" : "");
                    } catch (IOException e) {
                        LOGGER.warn("Could not put the default {} in place", rel, e);
                    }
                }
            }
            state.setProperty("lastStart", Long.toString(System.currentTimeMillis()));
            Files.createDirectories(stateFile.getParent());
            try (OutputStream out = Files.newOutputStream(stateFile)) {
                state.store(out, "State of the default configs of Quality Lite: delete this folder before you pack the game for others");
            }
            if (copied > 0) LOGGER.info("{} default file(s) put in place", copied);
        } catch (Throwable t) {
            LOGGER.warn("The default configs could not be applied", t);
        }
    }

    private static Map<String, Path> collect(Path dir, Path game, Path config) throws IOException {
        Map<String, Path> map = new HashMap<>();
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                String rel = dir.relativize(file).toString().replace('\\', '/');
                String name = file.getFileName().toString();
                if (name.startsWith(".") || rel.equals(SETTINGS) || rel.equalsIgnoreCase("README.txt")) continue;
                Path target;
                if (!rel.contains("/") && GAME_FILES.contains(rel)) target = game.resolve(rel);
                else if (rel.startsWith("gamedir/")) target = game.resolve(rel.substring(8));
                else target = config.resolve(rel);
                target = target.normalize();
                if (!target.startsWith(game.normalize())) continue;
                map.put(rel, target);
            }
        }
        return map;
    }

    private static boolean crashedSince(Path game, long since) {
        Path crashes = game.resolve("crash-reports");
        if (!Files.isDirectory(crashes)) return false;
        try (Stream<Path> files = Files.list(crashes)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                if (file.getFileName().toString().startsWith("crash-") && Files.getLastModifiedTime(file).toMillis() > since) return true;
            }
        } catch (IOException ignored) {}
        return false;
    }

    private static boolean isBroken(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        try {
            if (Files.size(file) == 0 && (name.endsWith(".toml") || name.endsWith(".json"))) return true;
            if (name.endsWith(".toml")) {
                try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    new com.electronwill.nightconfig.toml.TomlParser().parse(reader);
                }
            } else if (name.endsWith(".json")) {
                try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    com.google.gson.JsonParser.parseReader(reader);
                }
            }
        } catch (IOException | RuntimeException e) {
            return true;
        } catch (Throwable t) {
            return false;   // the parser is not there: nothing can be said
        }
        return false;
    }

    private static Properties load(Path file) {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException ignored) {}
        return p;
    }

    private static boolean flag(Properties p, String key, boolean fallback) {
        String v = p.getProperty(key);
        return v == null ? fallback : Boolean.parseBoolean(v.trim());
    }

    /** The default key of a key mapping as options.txt of the folder has it (the name of the key, such as key.keyboard.j), or null. */
    public static synchronized String defaultKey(String mapping) {
        if (keys == null) {
            keys = new HashMap<>();
            try {
                Path file = FMLPaths.CONFIGDIR.get().resolve("defaultoptions").resolve("options.txt");
                if (Files.isRegularFile(file)) {
                    for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                        if (!line.startsWith("key_")) continue;
                        String[] parts = line.substring(4).split(":");
                        if (parts.length >= 2) keys.put(parts[0], parts[1]);
                    }
                }
            } catch (Throwable t) {
                LOGGER.warn("options.txt of the defaults could not be read", t);
            }
        }
        return keys.get(mapping);
    }

    private DefaultOptions() {}
}
