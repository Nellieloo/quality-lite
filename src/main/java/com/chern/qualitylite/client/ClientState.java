package com.chern.qualitylite.client;

import com.chern.qualitylite.QualityLite;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** What the player switched with a key is remembered between game starts, in config/qualitylite_keys.properties. */
final class ClientState {
    private static final Properties VALUES = new Properties();
    private static boolean loaded;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("qualitylite_keys.properties");
    }

    static boolean get(String key, boolean fallback) {
        if (!loaded) {
            loaded = true;
            if (Files.exists(file())) {
                try (Reader in = Files.newBufferedReader(file())) {
                    VALUES.load(in);
                } catch (IOException e) {
                    QualityLite.LOGGER.warn("Cannot read {}", file(), e);
                }
            }
        }
        String value = VALUES.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    static void set(String key, boolean value) {
        get(key, value);
        VALUES.setProperty(key, Boolean.toString(value));
        try (Writer out = Files.newBufferedWriter(file())) {
            VALUES.store(out, "Quality Lite: states switched with keys");
        } catch (IOException e) {
            QualityLite.LOGGER.warn("Cannot write {}", file(), e);
        }
    }

    private ClientState() {}
}
