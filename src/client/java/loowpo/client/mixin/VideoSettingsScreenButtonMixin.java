package loowpo.client.mixin;

import loowpo.client.screen.LoowpoSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a "Loowpo Settings" button (top-right) to vanilla Video Settings,
 * in the spirit of Sodium's settings entry. Verified target: in 26.4,
 * {@code VideoSettingsScreen.addOptions()} runs inside
 * {@code OptionsSubScreen.init()} before widgets are visited.
 *
 * <p>{@code addRenderableWidget} is inherited from {@code Screen}; a
 * {@code @Shadow} for it is not located when this mixin targets the
 * subclass (proven in the dev-run log), so it is invoked reflectively.
 * This runs once per screen init, so the reflection cost is irrelevant.
 */
@Mixin(VideoSettingsScreen.class)
public abstract class VideoSettingsScreenButtonMixin {
	@Inject(method = "addOptions", at = @At("RETURN"))
	private void loowpo$addSettingsButton(final CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		Button button = Button.builder(
			Component.literal("Loowpo Settings"),
			btn -> Minecraft.getInstance().gui.setScreen(new LoowpoSettingsScreen(self))
		).bounds(self.width - 110, 8, 100, 20).build();
		try {
			var method = Screen.class.getDeclaredMethod("addRenderableWidget", GuiEventListener.class);
			method.setAccessible(true);
			method.invoke(self, button);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("[loowpo] failed to add settings button to Video Settings", e);
		}
	}
}
