package loowpo.client.mixin;

import loowpo.client.config.LoowpoConfig;
import net.minecraft.client.multiplayer.ChunkBatchSizeCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Scales the client-paced chunk ingest rate (verified in 26.4:
 * {@code getDesiredChunksPerTick() = 7_000_000 / aggregatedNanosPerChunk}).
 * Below 1.0 the server sends chunks more slowly (smoother ingest, slower
 * terrain arrival); above 1.0 it sends them faster. No effect on the
 * memory connection used in singleplayer.
 */
@Mixin(ChunkBatchSizeCalculator.class)
public abstract class ChunkBatchSizeCalculatorMixin {
	@Inject(method = "getDesiredChunksPerTick", at = @At("RETURN"), cancellable = true)
	private void loowpo$scaleDesiredChunks(final CallbackInfoReturnable<Float> cir) {
		LoowpoConfig config = LoowpoConfig.get();
		if (config.enabled && config.chunkIngestScale != 1.0f) {
			cir.setReturnValue(cir.getReturnValue() * config.chunkIngestScale);
		}
	}
}
