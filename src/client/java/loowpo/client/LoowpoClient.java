package loowpo.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Empty client entrypoint (plan step 1: a mod that loads, nothing more).
 * No mixins, no rendering changes, no optimizations are active yet.
 */
public final class LoowpoClient implements ClientModInitializer {
	public static final String MOD_ID = "loowpo";

	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// No explicit constructor: Fabric Loader instantiates entrypoints
	// reflectively and cannot access a private constructor.

	@Override
	public void onInitializeClient() {
		LOGGER.info("[{}] client initializer ran (empty scaffold; no optimizations active)", MOD_ID);
	}
}
