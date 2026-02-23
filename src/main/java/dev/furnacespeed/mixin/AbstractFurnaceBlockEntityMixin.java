package dev.furnacespeed.mixin;

import dev.furnacespeed.config.FurnaceSpeedConfig;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects into {@link AbstractFurnaceBlockEntity#tick} to multiply the number
 * of smelting ticks processed per server tick.
 *
 * <p>Fabric Loom generates a {@code furnacespeed.refmap.json} and bundles it
 * into the JAR during {@code ./gradlew build}. This refMap translates the Yarn
 * method name ({@code tick}) to the correct intermediary/obfuscated name at
 * runtime — so using Yarn names here is correct and portable.</p>
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {

    /** Guards against recursive injection when running extra ticks. */
    private boolean furnacespeed$ticking = false;

    @Inject(
            method = "tick(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;Lnet/minecraft/block/entity/AbstractFurnaceBlockEntity;)V",
            at = @At("TAIL")
    )
    private static void furnacespeed$onTick(
            ServerWorld world,
            BlockPos pos,
            BlockState state,
            AbstractFurnaceBlockEntity furnace,
            CallbackInfo ci) {

        AbstractFurnaceBlockEntityMixin self = (AbstractFurnaceBlockEntityMixin) (Object) furnace;

        // Prevent the injected extra calls from triggering this handler again
        if (self.furnacespeed$ticking) {
            return;
        }

        int multiplier = FurnaceSpeedConfig.getInstance().getSmeltingTicksPerServerTick();
        if (multiplier <= 1) {
            return;
        }

        self.furnacespeed$ticking = true;
        try {
            // Vanilla already ran tick once; run (multiplier-1) additional times
            for (int i = 1; i < multiplier; i++) {
                AbstractFurnaceBlockEntity.tick(world, pos, state, furnace);
                // Re-read BlockState in case furnace toggled lit/unlit
                state = world.getBlockState(pos);
            }
        } finally {
            self.furnacespeed$ticking = false;
        }
    }
}
