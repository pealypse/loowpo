package loowpo.client.mixin;

import loowpo.client.config.LoowpoConfig;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Render-streaming cap: lowers the effective render distance used for the
 * render-section storage radius ({@code ViewArea}) and fog, so sections
 * beyond the cap are never allocated, meshed, or drawn. Server-sent chunk
 * data is untouched. Verified target: {@code Options.getEffectiveRenderDistance()}
 * returns {@code min(renderDistance, serverRenderDistance)} in 26.4.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {
	@Inject(method = "getEffectiveRenderDistance", at = @At("RETURN"), cancellable = true)
	private void loowpo$capEffectiveRenderDistance(final CallbackInfoReturnable<Integer> cir) {
		LoowpoConfig config = LoowpoConfig.get();
		if (config.streamingCapActive() && config.streamRadiusChunks < cir.getReturnValue()) {
			cir.setReturnValue(config.streamRadiusChunks);
		}
	}
}
