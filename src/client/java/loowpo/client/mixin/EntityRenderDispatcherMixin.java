package loowpo.client.mixin;

import loowpo.client.config.LoowpoConfig;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Absolute entity render-distance cap, on top of vanilla's own visibility
 * rules. Verified target: {@code EntityRenderDispatcher.shouldRender}
 * in 26.4 delegates to the per-type renderer with the camera position
 * passed in, which is exactly what this check needs.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void loowpo$cullBeyondCap(
		final Entity entity,
		final Frustum culler,
		final double camX,
		final double camY,
		final double camZ,
		final float partialTicks,
		final CallbackInfoReturnable<Boolean> cir
	) {
		LoowpoConfig config = LoowpoConfig.get();
		if (!config.entityCapActive()) {
			return;
		}
		Vec3 pos = entity.getPosition(partialTicks);
		double dx = pos.x() - camX;
		double dy = pos.y() - camY;
		double dz = pos.z() - camZ;
		double cap = config.entityDistanceBlocks;
		if (dx * dx + dy * dy + dz * dz > cap * cap) {
			cir.setReturnValue(false);
		}
	}
}
