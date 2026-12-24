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
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("{} initializing (Minecraft 1.21.11 Fabric)", NAME);
	}
}
