package loowpo.client;

import loowpo.client.config.LoowpoConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint. Loads the persistent config; all behaviour lives in
 * mixins that read {@link LoowpoConfig#get()} live. No explicit constructor:
 * Fabric Loader instantiates entrypoints reflectively and cannot access a
 * private one.
 */
public final class LoowpoClient implements ClientModInitializer {
	public static final String MOD_ID = "loowpo";

	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		LoowpoConfig config = LoowpoConfig.load(FabricLoader.getInstance().getConfigDir());
		LOGGER.info(
			"[{}] settings loaded (enabled={}, streamingEnabled={}, streamRadiusChunks={}, entityCullingEnabled={}, entityDistanceBlocks={}, chunkIngestScale={})",
			MOD_ID,
			config.enabled,
			config.streamingEnabled,
			config.streamRadiusChunks,
			config.entityCullingEnabled,
			config.entityDistanceBlocks,
			config.chunkIngestScale
		);
	}
}
