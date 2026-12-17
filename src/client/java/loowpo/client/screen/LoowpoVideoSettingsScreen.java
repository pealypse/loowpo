package loowpo.client.screen;

import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import loowpo.client.config.LoowpoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.util.Util.OS;
import org.jspecify.annotations.Nullable;

/**
 * Loowpo's replacement Video Settings screen (opened instead of vanilla's
 * by {@code VideoSettingsRedirectMixin}). Original implementation built on
 * vanilla's own {@link OptionInstance} model: sidebar pages
 * (General / Quality / Performance / Loowpo / Advanced), text search,
 * scrolling option grid, and deferred Apply / Undo / Done — nothing is
 * persisted until Apply, closing with pending changes undoes them.
 *
 * <p>Vanilla options are the real {@code OptionInstance}s from
 * {@link Options}, so every control behaves exactly as in vanilla
 * (including graphics backend, fullscreen mode, and the superclass'
 * mipmap/texture-reload handling in {@code removed()}).
 */
public final class LoowpoVideoSettingsScreen extends VideoSettingsScreen {
	private static final int ROW_H = 24;
	private static final int SIDEBAR_W = 104;
	private static final int CONTENT_X = SIDEBAR_W + 24;
	private static final int CONTENT_Y = 44;
	private static final int VIEWPORT_BOTTOM_PAD = 36;

	private record Page(String title, List<OptionInstance<?>> options, boolean loowpoPage) {
	}

	private final LoowpoConfig config;
	private final List<Page> pages = new ArrayList<>();
	private final Map<OptionInstance<?>, AbstractWidget> optionWidgets = new LinkedHashMap<>();
	private final List<AbstractWidget> contentWidgets = new ArrayList<>();
	private final Map<AbstractWidget, Integer> baseYPositions = new LinkedHashMap<>();
	private final Map<OptionInstance<?>, Object> snapshot = new LinkedHashMap<>();

	private int currentPage;
	private int scrollOffset;
	private int contentHeight;
	private String searchQuery = "";
	private boolean snapshotTaken;
	private @Nullable LoowpoConfig configSnapshot;
	private @Nullable EditBox searchBox;
	private @Nullable Button applyButton;
	private @Nullable Button undoButton;
	private @Nullable Button doneButton;
	private @Nullable StringWidget emptyStateWidget;
	private @Nullable Monitor fullscreenModeMonitor;
	private @Nullable OptionInstance<Integer> exclusiveFullscreenOption;

	public LoowpoVideoSettingsScreen(final Screen lastScreen, final Minecraft minecraft, final Options options) {
		super(lastScreen, minecraft, options);
		this.config = LoowpoConfig.get();
	}

	@Override
	protected void init() {
		this.buildPages();
		this.takeSnapshot();
		this.rebuildAll();
	}

	private void buildPages() {
		if (!this.pages.isEmpty()) {
			return;
		}
		Options o = this.options;
		this.exclusiveFullscreenOption = this.createExclusiveFullscreenOption();

		List<OptionInstance<?>> general = List.of(
			o.graphicsPreset(), o.renderDistance(), o.simulationDistance(), o.biomeBlendRadius(), o.mipmapLevels()
		);
		List<OptionInstance<?>> quality = List.of(
			o.ambientOcclusion(), o.cloudStatus(), o.particles(), o.entityShadows(), o.entityDistanceScaling(),
			o.cutoutLeaves(), o.cloudRange(), o.weatherRadius(), o.textureFiltering(), o.maxAnisotropyBit(),
			o.improvedFog(), o.improvedTransparency()
		);
		List<OptionInstance<?>> performance = new ArrayList<>(List.of(
			o.prioritizeChunkUpdates(), o.chunkSectionFadeInTime(), o.framerateLimit(), o.enableVsync(),
			o.inactivityFpsLimit(), o.preferredGraphicsBackend()
		));
		if (Util.getPlatform() == OS.WINDOWS) {
			performance.add(o.preferDXGIPresent());
		}
		List<OptionInstance<?>> advanced = new ArrayList<>(List.of(
			o.fullscreen(), o.gamma(), o.guiScale(), o.menuBackgroundBlurriness(), o.vignette(),
			o.attackIndicator(), o.showAutosaveIndicator()
		));
		advanced.add(1, this.exclusiveFullscreenOption);

		this.pages.add(new Page("General", general, false));
		this.pages.add(new Page("Quality", quality, false));
		this.pages.add(new Page("Performance", performance, false));
		this.pages.add(new Page("Loowpo", List.of(), true));
		this.pages.add(new Page("Advanced", advanced, false));
	}

	private OptionInstance<Integer> createExclusiveFullscreenOption() {
		Window window = this.minecraft.getWindow();
		this.fullscreenModeMonitor = window.findBestMonitor();
		int initialValue = this.fullscreenModeMonitor == null
			? -1
			: window.getPreferredFullscreenVideoMode().map(this.fullscreenModeMonitor::indexOfMode).orElse(-1);
		Component tooltip = Component.translatable("options.fullscreen.exclusive.mode.tooltip");
		return new OptionInstance<>(
			"options.fullscreen.exclusive.mode",
			OptionInstance.cachedConstantTooltip(tooltip),
			(caption, value) -> {
				if (this.fullscreenModeMonitor == null) {
					return Component.translatable("options.fullscreen.unavailable");
				}
				if (value == -1) {
					return Options.genericValueLabel(caption, Component.translatable("options.fullscreen.current"));
				}
				VideoMode mode = this.fullscreenModeMonitor.mode(value);
				return Options.genericValueLabel(
					caption,
					Component.translatable(
						"options.fullscreen.entry",
						new Object[]{mode.getWidth(), mode.getHeight(), mode.refreshRateLabel(), mode.getRedBits()}
					)
				);
			},
			new OptionInstance.IntRange(-1, this.fullscreenModeMonitor != null ? this.fullscreenModeMonitor.modeCount() - 1 : -1),
			initialValue,
			value -> {
				if (this.fullscreenModeMonitor != null) {
					window.setPreferredFullscreenVideoMode(value == -1 ? Optional.empty() : Optional.of(this.fullscreenModeMonitor.mode(value)));
				}
			}
		);
	}

	private void takeSnapshot() {
		this.snapshot.clear();
		for (Page page : this.pages) {
			for (OptionInstance<?> option : page.options()) {
				this.snapshot.put(option, option.get());
			}
		}
		LoowpoConfig copy = new LoowpoConfig();
		copy.enabled = this.config.enabled;
		copy.streamingEnabled = this.config.streamingEnabled;
		copy.streamRadiusChunks = this.config.streamRadiusChunks;
		copy.entityCullingEnabled = this.config.entityCullingEnabled;
		copy.entityDistanceBlocks = this.config.entityDistanceBlocks;
		copy.chunkIngestScale = this.config.chunkIngestScale;
		this.configSnapshot = copy;
		this.snapshotTaken = true;
	}

	private void rebuildAll() {
		this.clearWidgets();
		this.optionWidgets.clear();
		this.contentWidgets.clear();
		this.baseYPositions.clear();

		String titleText = "Video Settings";
		int titleX = this.width < 420 ? 8 : (this.width - this.font.width(titleText)) / 2;
		this.addRenderableWidget(new StringWidget(titleX, 10, SIDEBAR_W + 80, 10, Component.literal(titleText), this.font));

		for (int i = 0; i < this.pages.size(); i++) {
			final int pageIndex = i;
			String label = (i == this.currentPage ? "> " : "") + this.pages.get(i).title();
			Button pageButton = Button.builder(
				Component.literal(label),
				btn -> {
					this.currentPage = pageIndex;
					this.scrollOffset = 0;
					this.rebuildAll();
				}
			).bounds(8, CONTENT_Y + i * ROW_H, SIDEBAR_W, 20).build();
			this.addRenderableWidget(pageButton);
		}

		this.searchBox = new EditBox(this.font, this.width - 198, 8, 190, 20, Component.literal("Search settings"));
		this.searchBox.setHint(Component.literal("Search settings"));
		this.searchBox.setResponder(text -> {
			this.searchQuery = text == null ? "" : text.trim().toLowerCase();
			this.scrollOffset = 0;
			this.layoutContent();
		});
		if (!this.searchQuery.isEmpty()) {
			this.searchBox.setValue(this.searchQuery);
		}
		this.addRenderableWidget(this.searchBox);

		this.undoButton = Button.builder(Component.literal("Undo"), btn -> this.undoChanges(true))
			.bounds(this.width - 294, this.height - 28, 90, 20).build();
		this.applyButton = Button.builder(Component.literal("Apply"), btn -> this.applyChanges())
			.bounds(this.width - 196, this.height - 28, 90, 20).build();
		this.doneButton = Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
			.bounds(this.width - 98, this.height - 28, 90, 20).build();
		this.addRenderableWidget(this.undoButton);
		this.addRenderableWidget(this.applyButton);
		this.addRenderableWidget(this.doneButton);
		// Escape hatch back to the genuine vanilla screen (this class IS the
		// video settings screen while Loowpo is installed).
		this.addRenderableWidget(Button.builder(
			Component.literal("Vanilla Video Settings"),
			btn -> {
				if (this.hasPendingChanges()) {
					this.undoChanges(false);
				}
				Minecraft.getInstance().gui.setScreen(
					new VideoSettingsScreen(this.lastScreen, Minecraft.getInstance(), this.options)
				);
			}
		).bounds(8, this.height - 28, 150, 20).build());

		this.createContentWidgets();
		this.emptyStateWidget = new StringWidget(
			CONTENT_X, CONTENT_Y + 12, Math.max(60, this.width - CONTENT_X - 16), 10,
			Component.literal("No settings match your search."), this.font
		);
		this.emptyStateWidget.setVisible(false);
		this.addRenderableWidget(this.emptyStateWidget);
		this.layoutContent();
		this.updateControls();
	}

	@Override
	public void extractRenderState(final net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
		// Zone panels behind nav/content (subtle, over the blurred background
		// the Screen wrapper already drew) so groups read as groups.
		graphics.fill(4, 32, CONTENT_X - 8, this.height - 36, 0x55000000);
		graphics.fill(CONTENT_X - 8, 32, this.width - 4, this.height - 36, 0x44000000);
		super.extractRenderState(graphics);
	}

	private void createContentWidgets() {
		Page page = this.pages.get(this.currentPage);
		int available = this.width - CONTENT_X - 8;
		// Single wide column (vanilla's 310px "big entry" width): labels never
		// clip, reading order is a simple top-to-bottom scan.
		int colW = Math.min(310, available);
		int x = CONTENT_X + Math.max(0, (available - colW) / 2);
		int slot = 0;

		StringWidget header = new StringWidget(x, CONTENT_Y + slot * ROW_H, colW, 10, Component.literal(page.title()), this.font);
		this.registerContent(header, CONTENT_Y + slot * ROW_H);
		slot++;

		for (OptionInstance<?> option : page.options()) {
			AbstractWidget widget = option.createButton(this.options, x, CONTENT_Y + slot * ROW_H, colW);
			this.registerContent(widget, CONTENT_Y + slot * ROW_H);
			this.optionWidgets.put(option, widget);
			slot++;
		}
		if (page.loowpoPage()) {
			for (AbstractWidget widget : this.createLoowpoWidgets(slot, colW, x)) {
				this.registerContent(widget, CONTENT_Y + slot * ROW_H);
				slot++;
			}
		}
		this.contentHeight = Math.max(1, slot) * ROW_H;
	}

	private void registerContent(final AbstractWidget widget, final int baseY) {
		this.addRenderableWidget(widget);
		this.contentWidgets.add(widget);
		this.baseYPositions.put(widget, baseY);
	}

	private List<AbstractWidget> createLoowpoWidgets(final int firstSlot, final int colW, final int x) {
		LoowpoConfig c = this.config;
		List<AbstractWidget> widgets = new ArrayList<>();
		int slot = firstSlot;
		widgets.add(this.withTooltip(CycleButton.onOffBuilder(c.enabled)
			.create(x, CONTENT_Y + slot * ROW_H, colW, 20, Component.literal("Loowpo: Enabled"), (b, v) -> c.enabled = v),
			"Master switch for all Loowpo tweaks."));
		slot++;
		widgets.add(this.withTooltip(CycleButton.onOffBuilder(c.streamingEnabled)
			.create(x, CONTENT_Y + slot * ROW_H, colW, 20, Component.literal("Loowpo: Stream cap"), (b, v) -> c.streamingEnabled = v),
			"Caps effective render distance to Stream radius below."));
		slot++;
		widgets.add(this.withTooltip(CycleButton.<Integer>builder(
				(Integer v) -> Component.literal(v == 0 ? "Vanilla" : v + " chunks"),
				() -> c.streamRadiusChunks
			)
			.withValues(List.of(0, 2, 4, 6, 8, 10, 12, 16, 20, 24, 32))
			.create(x, CONTENT_Y + slot * ROW_H, colW, 20, Component.literal("Loowpo: Stream radius"), (b, v) -> c.streamRadiusChunks = v),
			"Sections beyond this radius are not meshed or drawn. Vanilla = no cap."));
		slot++;
		widgets.add(this.withTooltip(CycleButton.onOffBuilder(c.entityCullingEnabled)
			.create(x, CONTENT_Y + slot * ROW_H, colW, 20, Component.literal("Loowpo: Entity cap"), (b, v) -> c.entityCullingEnabled = v),
			"Caps how far entities are drawn from the camera."));
		slot++;
		widgets.add(this.withTooltip(CycleButton.<Integer>builder(
				(Integer v) -> Component.literal(v == 0 ? "Vanilla" : v + " blocks"),
				() -> c.entityDistanceBlocks
			)
			.withValues(List.of(0, 32, 48, 64, 96, 128, 192))
			.create(x, CONTENT_Y + slot * ROW_H, colW, 20, Component.literal("Loowpo: Entity distance"), (b, v) -> c.entityDistanceBlocks = v),
			"Entities beyond this distance are hidden. Vanilla = no extra cap."));
		slot++;
		widgets.add(this.withTooltip(CycleButton.<Float>builder(
				(Float v) -> Component.literal("x" + v),
				() -> c.chunkIngestScale
			)
			.withValues(List.of(0.5f, 1.0f, 1.5f, 2.0f))
			.create(x, CONTENT_Y + slot * ROW_H, colW, 20, Component.literal("Loowpo: Chunk ingest"), (b, v) -> c.chunkIngestScale = v),
			"Scales client chunk-batch request rate (multiplayer). Lower = slower, smoother arrival."));
		return widgets;
	}

	private AbstractWidget withTooltip(final AbstractWidget widget, final String text) {
		widget.setTooltip(Tooltip.create(Component.literal(text)));
		return widget;
	}

	private void layoutContent() {
		int maxScroll = Math.max(0, this.contentHeight - (this.height - VIEWPORT_BOTTOM_PAD - CONTENT_Y));
		this.scrollOffset = Math.clamp(this.scrollOffset, 0, maxScroll);
		boolean anyVisible = false;
		for (AbstractWidget widget : this.contentWidgets) {
			boolean matches = this.searchQuery.isEmpty()
				|| widget.getMessage().getString().toLowerCase().contains(this.searchQuery);
			int wy = this.baseYPositions.getOrDefault(widget, CONTENT_Y) - this.scrollOffset;
			// Hide rows outside the viewport instead of drawing them over
			// the header/footer zones while scrolling.
			boolean inView = wy + 20 > CONTENT_Y - 4 && wy < this.height - VIEWPORT_BOTTOM_PAD;
			widget.setVisible(matches && inView);
			widget.setY(wy);
			anyVisible |= matches && inView;
		}
		if (this.emptyStateWidget != null) {
			this.emptyStateWidget.setVisible(this.searchQuery.isEmpty() ? false : !anyVisible);
		}
	}

	private boolean hasPendingChanges() {
		if (!this.snapshotTaken) {
			return false;
		}
		for (Map.Entry<OptionInstance<?>, Object> entry : this.snapshot.entrySet()) {
			if (!Objects.equals(entry.getKey().get(), entry.getValue())) {
				return true;
			}
		}
		LoowpoConfig s = this.configSnapshot;
		return s == null
			|| this.config.enabled != s.enabled
			|| this.config.streamingEnabled != s.streamingEnabled
			|| this.config.streamRadiusChunks != s.streamRadiusChunks
			|| this.config.entityCullingEnabled != s.entityCullingEnabled
			|| this.config.entityDistanceBlocks != s.entityDistanceBlocks
			|| Float.compare(this.config.chunkIngestScale, s.chunkIngestScale) != 0;
	}

	private void updateControls() {
		boolean pending = this.hasPendingChanges();
		if (this.applyButton != null) {
			this.applyButton.active = pending;
		}
		if (this.undoButton != null) {
			this.undoButton.setVisible(pending);
			this.undoButton.active = pending;
		}
		if (this.doneButton != null) {
			this.doneButton.active = !pending;
		}
	}

	@SuppressWarnings("unchecked")
	private static <T> void restoreOption(final OptionInstance<T> option, final Object value) {
		option.set((T) value);
	}

	private void applyChanges() {
		boolean geometryChanged = this.configSnapshot == null
			|| this.config.enabled != this.configSnapshot.enabled
			|| this.config.streamingEnabled != this.configSnapshot.streamingEnabled
			|| this.config.streamRadiusChunks != this.configSnapshot.streamRadiusChunks;
		this.options.save();
		this.config.save();
		if (geometryChanged) {
			Minecraft.getInstance().levelExtractor.allChanged();
		}
		this.takeSnapshot();
		this.updateControls();
	}

	private void undoChanges(final boolean rebuild) {
		for (Map.Entry<OptionInstance<?>, Object> entry : this.snapshot.entrySet()) {
			restoreOption(entry.getKey(), entry.getValue());
		}
		if (this.configSnapshot != null) {
			LoowpoConfig s = this.configSnapshot;
			this.config.enabled = s.enabled;
			this.config.streamingEnabled = s.streamingEnabled;
			this.config.streamRadiusChunks = s.streamRadiusChunks;
			this.config.entityCullingEnabled = s.entityCullingEnabled;
			this.config.entityDistanceBlocks = s.entityDistanceBlocks;
			this.config.chunkIngestScale = s.chunkIngestScale;
		}
		this.scrollOffset = 0;
		if (rebuild) {
			this.rebuildAll();
		}
	}

	@Override
	public void tick() {
		this.updateControls();
		AbstractWidget aniso = this.optionWidgets.get(this.options.maxAnisotropyBit());
		if (aniso != null) {
			aniso.active = this.options.textureFiltering().get() == TextureFilteringMethod.ANISOTROPIC;
		}
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		if (x >= CONTENT_X && y >= CONTENT_Y && y < this.height - VIEWPORT_BOTTOM_PAD) {
			int maxScroll = Math.max(0, this.contentHeight - (this.height - VIEWPORT_BOTTOM_PAD - CONTENT_Y));
			this.scrollOffset = Math.clamp(this.scrollOffset - (int) (scrollY * ROW_H), 0, maxScroll);
			this.layoutContent();
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.isEscape()) {
			if (!this.searchQuery.isEmpty()) {
				this.searchQuery = "";
				if (this.searchBox != null) {
					this.searchBox.setValue("");
				}
				this.scrollOffset = 0;
				this.layoutContent();
				return true;
			}
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		if (this.hasPendingChanges()) {
			this.undoChanges(false);
		}
		super.onClose();
	}
}
