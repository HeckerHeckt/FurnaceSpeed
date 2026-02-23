package dev.furnacespeed.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.furnacespeed.config.FurnaceSpeedConfig;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

/**
 * Registers the {@code /furnaceSpeed <ticks>} command.
 *
 * <p>The command sets how many smelting ticks are processed per server tick for
 * all furnace-type block entities in the currently running world. The value is
 * immediately persisted to the per-world config file.</p>
 *
 * <p><b>Usage:</b></p>
 * <pre>
 *   /furnaceSpeed 1       – vanilla speed (default)
 *   /furnaceSpeed 5       – 5× faster than vanilla
 *   /furnaceSpeed 1000    – maximum allowed value
 * </pre>
 *
 * <p>Permission level 2 (operator) is required.</p>
 */
public class FurnaceSpeedCommand {

    private FurnaceSpeedCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("furnaceSpeed")
                        .requires(source -> source.hasPermissionLevel(2))

                        // /furnaceSpeed  — display current value
                        .executes(FurnaceSpeedCommand::executeGet)

                        // /furnaceSpeed <ticks>  — set new value
                        .then(CommandManager.argument("ticks",
                                        IntegerArgumentType.integer(
                                                FurnaceSpeedConfig.MIN_SPEED,
                                                FurnaceSpeedConfig.MAX_SPEED))
                                .executes(FurnaceSpeedCommand::executeSet))
        );
    }

    // -------------------------------------------------------------------------
    // Executors
    // -------------------------------------------------------------------------

    /** Displays the current smelting speed. */
    private static int executeGet(CommandContext<ServerCommandSource> ctx) {
        int current = FurnaceSpeedConfig.getInstance().getSmeltingTicksPerServerTick();
        ctx.getSource().sendFeedback(
                () -> Text.literal(
                        "[FurnaceSpeed] Current smelting speed: " + current
                                + " tick(s) per server tick."),
                false);
        return current;
    }

    /** Sets a new smelting speed and saves the config immediately. */
    private static int executeSet(CommandContext<ServerCommandSource> ctx) {
        int requested = IntegerArgumentType.getInteger(ctx, "ticks");
        int applied = FurnaceSpeedConfig.getInstance().setSmeltingTicksPerServerTick(requested);

        // Persist immediately so the value survives a crash
        FurnaceSpeedConfig.getInstance().save(ctx.getSource().getServer());

        ctx.getSource().sendFeedback(
                () -> Text.literal(
                        "[FurnaceSpeed] Smelting speed set to " + applied
                                + " tick(s) per server tick."),
                true /* broadcast to ops */);

        return applied;
    }
}
