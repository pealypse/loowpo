package loowpo.client.mixin;

import java.util.function.Supplier;
import loowpo.client.screen.LoowpoVideoSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Redirects the Video Settings entry itself: the button vanilla builds for
 * {@code options.video} in {@code OptionsScreen.openScreenButton} now
 * opens Loowpo's own video settings screen instead of vanilla's. Verified
 * target: {@code openScreenButton(Component, Supplier)} is the single
 * helper behind every options-page button in 26.4 (OptionsScreen.java:114).
 */
@Mixin(OptionsScreen.class)
public abstract class VideoSettingsRedirectMixin {
	@Inject(method = "openScreenButton", at = @At("HEAD"), cancellable = true)
	private void loowpo$replaceVideoSettingsButton(
		final Component message,
		final Supplier<Screen> supplier,
		final CallbackInfoReturnable<Button> cir
	) {
		if (!message.getString().equals(Component.translatable("options.video").getString())) {
			return;
		}
		Screen self = (Screen) (Object) this;
		Button button = Button.builder(
			message,
			btn -> Minecraft.getInstance().gui.setScreen(
				new LoowpoVideoSettingsScreen(self, Minecraft.getInstance(), Minecraft.getInstance().options)
			)
		).build();
		cir.setReturnValue(button);
	}
}
