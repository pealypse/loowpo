package loowpo.client.screen;

import java.util.List;
import loowpo.client.config.LoowpoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Loowpo's own tweaks screen, opened from a button inside vanilla Video
 * Settings. Every control writes straight into the live
 * {@link LoowpoConfig} singleton; closing the screen persists it and, only
 * if a geometry-affecting value changed, rebuilds render data through
 * vanilla's own {@code levelExtractor.allChanged()} path. All widget and
 * screen APIs verified against 26.4 sources ({@code genSources}).
 */
public final class LoowpoSettingsScreen extends Screen {
	private final Screen parent;
	private final LoowpoConfig config;
	private boolean needsApply;

	public LoowpoSettingsScreen(final Screen parent) {
		super(Component.literal("Loowpo Settings"));
		this.parent = parent;
		this.config = LoowpoConfig.get();
	}

	@Override
	protected void init() {
		int x = this.width / 2 - 100;
		int w = 200;
		int y = this.height / 2 - 84;
		this.addRenderableWidget(new StringWidget(x, y - 24, w, 10, this.title, this.font));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.config.enabled)
			.create(x, y, w, 20, Component.literal("Loowpo enabled"), (button, value) -> {
				this.config.enabled = value;
				this.needsApply = true;
			}));
		y += 24;
		this.addRenderableWidget(CycleButton.onOffBuilder(this.config.streamingEnabled)
			.create(x, y, w, 20, Component.literal("Render streaming cap"), (button, value) -> {
				this.config.streamingEnabled = value;
				this.needsApply = true;
			}));
		y += 24;
		this.addRenderableWidget(CycleButton.<Integer>builder(
				(Integer v) -> Component.literal(v == 0 ? "Vanilla" : v + " chunks"),
				() -> this.config.streamRadiusChunks
			)
			.withValues(List.of(0, 2, 4, 6, 8, 10, 12, 16, 20, 24, 32))
			.create(x, y, w, 20, Component.literal("Stream radius"), (button, value) -> {
				this.config.streamRadiusChunks = value;
				this.needsApply = true;
			}));
		y += 24;
		this.addRenderableWidget(CycleButton.onOffBuilder(this.config.entityCullingEnabled)
			.create(x, y, w, 20, Component.literal("Entity distance cap"), (button, value) -> this.config.entityCullingEnabled = value));
		y += 24;
		this.addRenderableWidget(CycleButton.<Integer>builder(
				(Integer v) -> Component.literal(v == 0 ? "Vanilla" : v + " blocks"),
				() -> this.config.entityDistanceBlocks
			)
			.withValues(List.of(0, 32, 48, 64, 96, 128, 192))
			.create(x, y, w, 20, Component.literal("Entity distance"), (button, value) -> this.config.entityDistanceBlocks = value));
		y += 24;
		this.addRenderableWidget(CycleButton.<Float>builder(
				(Float v) -> Component.literal("x" + v),
				() -> this.config.chunkIngestScale
			)
			.withValues(List.of(0.5f, 1.0f, 1.5f, 2.0f))
			.create(x, y, w, 20, Component.literal("Chunk ingest rate"), (button, value) -> this.config.chunkIngestScale = value));
		y += 24;

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
			.bounds(x, y, w, 20)
			.build());
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		this.extractMenuBackground(graphics);
		super.extractRenderState(graphics);
	}

	@Override
	public void onClose() {
		this.config.save();
		if (this.needsApply) {
			// Rebuilds the render-section storage (ViewArea) at the new
			// effective render distance; internally no-ops outside a world.
			Minecraft.getInstance().levelExtractor.allChanged();
		}
		this.minecraft.gui.setScreen(this.parent);
	}
}
