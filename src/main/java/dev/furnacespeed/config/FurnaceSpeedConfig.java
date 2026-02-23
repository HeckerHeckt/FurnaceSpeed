package dev.furnacespeed.config;

import dev.furnacespeed.FurnaceSpeedMod;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Manages the per-world furnace speed setting.
 *
 * <p>The config is stored as a plain text file inside the world's root directory:
 * {@code <world>/furnacespeed.cfg}. The file contains a single integer representing
 * how many smelting ticks are processed per server tick.</p>
 *
 * <p>This class is a thread-safe singleton that can be queried from the Mixin
 * without holding a reference to the server.</p>
 */
public class FurnaceSpeedConfig {

    /** Default multiplier: vanilla behaviour (1 smelting-tick per server-tick). */
    public static final int DEFAULT_SPEED = 1;

    /** Minimum allowed value (cannot be 0 or negative). */
    public static final int MIN_SPEED = 1;

    /** Maximum allowed value to prevent server lock-up from an excessively high value. */
    public static final int MAX_SPEED = 1000;

    private static final String FILE_NAME = "furnacespeed.cfg";

    // Singleton
    private static final FurnaceSpeedConfig INSTANCE = new FurnaceSpeedConfig();

    private volatile int smeltingTicksPerServerTick = DEFAULT_SPEED;

    private FurnaceSpeedConfig() {}

    public static FurnaceSpeedConfig getInstance() {
        return INSTANCE;
    }

    // -------------------------------------------------------------------------
    // Accessors
    // -------------------------------------------------------------------------

    /** Returns the currently active speed multiplier. */
    public int getSmeltingTicksPerServerTick() {
        return smeltingTicksPerServerTick;
    }

    /**
     * Sets the speed multiplier.
     *
     * @param value desired multiplier; will be clamped to [{@link #MIN_SPEED}, {@link #MAX_SPEED}]
     * @return the clamped value that was actually applied
     */
    public int setSmeltingTicksPerServerTick(int value) {
        int clamped = Math.max(MIN_SPEED, Math.min(MAX_SPEED, value));
        this.smeltingTicksPerServerTick = clamped;
        return clamped;
    }

    // -------------------------------------------------------------------------
    // Persistence
    // -------------------------------------------------------------------------

    /**
     * Loads the config from the world folder.
     * Falls back to {@link #DEFAULT_SPEED} if the file does not exist or is invalid.
     *
     * @param server the running {@link MinecraftServer} whose world folder is used
     */
    public void load(MinecraftServer server) {
        Path configFile = resolveConfigPath(server);
        if (!Files.exists(configFile)) {
            FurnaceSpeedMod.LOGGER.info("[FurnaceSpeed] No config found at {}; using default speed {}.",
                    configFile, DEFAULT_SPEED);
            smeltingTicksPerServerTick = DEFAULT_SPEED;
            return;
        }

        try {
            String raw = Files.readString(configFile, StandardCharsets.UTF_8).trim();
            int parsed = Integer.parseInt(raw);
            int applied = setSmeltingTicksPerServerTick(parsed);
            FurnaceSpeedMod.LOGGER.info("[FurnaceSpeed] Loaded speed {} (raw: {}) from {}.",
                    applied, parsed, configFile);
        } catch (NumberFormatException e) {
            FurnaceSpeedMod.LOGGER.warn("[FurnaceSpeed] Invalid value in {}; using default {}.",
                    configFile, DEFAULT_SPEED);
            smeltingTicksPerServerTick = DEFAULT_SPEED;
        } catch (IOException e) {
            FurnaceSpeedMod.LOGGER.error("[FurnaceSpeed] Failed to read {}; using default {}.",
                    configFile, DEFAULT_SPEED, e);
            smeltingTicksPerServerTick = DEFAULT_SPEED;
        }
    }

    /**
     * Saves the current speed value to the world folder.
     *
     * @param server the running {@link MinecraftServer} whose world folder is used
     */
    public void save(MinecraftServer server) {
        Path configFile = resolveConfigPath(server);
        try {
            Files.writeString(configFile,
                    String.valueOf(smeltingTicksPerServerTick),
                    StandardCharsets.UTF_8);
            FurnaceSpeedMod.LOGGER.info("[FurnaceSpeed] Saved speed {} to {}.",
                    smeltingTicksPerServerTick, configFile);
        } catch (IOException e) {
            FurnaceSpeedMod.LOGGER.error("[FurnaceSpeed] Failed to save config to {}.", configFile, e);
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Resolves the path {@code <world-folder>/furnacespeed.cfg}.
     *
     * <p>The world folder is the directory that contains {@code level.dat} and is
     * available via {@link MinecraftServer#getSavePath}.</p>
     */
    private Path resolveConfigPath(MinecraftServer server) {
        // getLevelStorage().getSavePath(WorldSavePath.ROOT) returns the world root dir.
        return server.getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve(FILE_NAME);
    }
}
