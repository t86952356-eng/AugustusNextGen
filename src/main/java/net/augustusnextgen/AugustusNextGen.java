package net.augustusnextgen;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AugustusNextGen — the Augustus client reborn as a Fabric mod for
 * Minecraft 1.21.11. This is the common (environment independent)
 * entrypoint; client-only setup lives in
 * {@link net.augustusnextgen.client.AugustusNextGenClient}.
 */
public class AugustusNextGen implements ModInitializer {

	public static final String MOD_ID = "augustusnextgen";
	public static final String NAME = "AugustusNextGen";
	public static final String VERSION = "v0.2.0-dev";
	/** Accent color of the client until the client-color setting lands (phase 3). */
	public static final int CLIENT_COLOR = 0xFF36E2FF;
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("{} initializing (Minecraft 1.21.11 Fabric)", NAME);
	}
}
