package loowpo.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Persistent client settings, stored as {@code config/loowpo.json} in the
 * game directory. Loaded once at client init; mixins read the singleton
 * live, so toggling a value in the settings screen takes effect without
 * restarting the game. Defaults reproduce vanilla visuals.
 */
public final class LoowpoConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("loowpo");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final float[] ALLOWED_INGEST_SCALES = {0.5f, 1.0f, 1.5f, 2.0f};

	private static LoowpoConfig instance = new LoowpoConfig();

	private transient Path file;

	/** Master switch. False = fully vanilla behaviour from every mixin. */
	public boolean enabled = true;
	/** Apply the effective-render-distance cap below. */
	public boolean streamingEnabled = true;
	/** 0 = vanilla effective render distance; otherwise cap in chunks. */
	public int streamRadiusChunks = 0;
	/** Apply the absolute entity render-distance cap below. */
	public boolean entityCullingEnabled = true;
	/** 0 = vanilla entity visibility; otherwise hide entities beyond this many blocks. */
	public int entityDistanceBlocks = 0;
	/** Multiplier on the client's requested chunk-ingest rate (multiplayer pacing). */
	public float chunkIngestScale = 1.0f;

	public LoowpoConfig() {
	}

	public static LoowpoConfig get() {
		return instance;
	}

	public static LoowpoConfig load(final Path configDir) {
		LoowpoConfig config = new LoowpoConfig();
		config.file = configDir.resolve("loowpo.json");
		instance = config;
		if (Files.isRegularFile(config.file)) {
			try (Reader reader = Files.newBufferedReader(config.file)) {
				LoowpoConfig parsed = GSON.fromJson(reader, LoowpoConfig.class);
				if (parsed != null) {
					parsed.file = config.file;
					instance = parsed;
					config = parsed;
				}
			} catch (IOException | RuntimeException e) {
				LOGGER.warn("[loowpo] could not read config, using defaults: {}", e.getMessage());
			}
		}
		config.clamp();
		return config;
	}

	public void save() {
		if (this.file == null) {
			return;
		}
		this.clamp();
		try {
			Files.createDirectories(this.file.getParent());
			try (Writer writer = Files.newBufferedWriter(this.file)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			LOGGER.warn("[loowpo] could not save config: {}", e.getMessage());
		}
	}

	public void clamp() {
		if (this.streamRadiusChunks != 0) {
			this.streamRadiusChunks = Math.clamp(this.streamRadiusChunks, 2, 32);
		}
		if (this.entityDistanceBlocks != 0) {
			this.entityDistanceBlocks = Math.clamp(this.entityDistanceBlocks, 16, 256);
		}
		float nearest = ALLOWED_INGEST_SCALES[0];
		for (float scale : ALLOWED_INGEST_SCALES) {
			if (Math.abs(scale - this.chunkIngestScale) < Math.abs(nearest - this.chunkIngestScale)) {
				nearest = scale;
			}
		}
		this.chunkIngestScale = nearest;
	}

	public boolean streamingCapActive() {
		return this.enabled && this.streamingEnabled && this.streamRadiusChunks > 0;
	}

	public boolean entityCapActive() {
		return this.enabled && this.entityCullingEnabled && this.entityDistanceBlocks > 0;
	}
}
