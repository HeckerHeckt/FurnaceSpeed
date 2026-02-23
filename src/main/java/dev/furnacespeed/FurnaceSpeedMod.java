package dev.furnacespeed;

import dev.furnacespeed.command.FurnaceSpeedCommand;
import dev.furnacespeed.config.FurnaceSpeedConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entrypoint for the FurnaceSpeed mod.
 *
 * <p>Registers commands and lifecycle hooks for loading/saving
 * the per-world furnace speed configuration.</p>
 */
public class FurnaceSpeedMod implements ModInitializer {

    public static final String MOD_ID = "furnacespeed";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("FurnaceSpeed mod initializing.");

        // Register /furnaceSpeed command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                FurnaceSpeedCommand.register(dispatcher));

        // Load config when a world is loaded (world folder becomes available)
        ServerWorldEvents.LOAD.register((server, world) -> {
            // Only act on the overworld to avoid loading multiple times
            if (world.getRegistryKey().equals(net.minecraft.world.World.OVERWORLD)) {
                FurnaceSpeedConfig.getInstance().load(server);
            }
        });

        // Save config when the server saves (triggered by /save-all or auto-save)
        ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) ->
                FurnaceSpeedConfig.getInstance().save(server));

        // Also save on server stop
        ServerLifecycleEvents.SERVER_STOPPING.register(server ->
                FurnaceSpeedConfig.getInstance().save(server));

        LOGGER.info("FurnaceSpeed mod initialized.");
    }
}
