package net.augustusnextgen.client;

import net.augustusnextgen.AugustusNextGen;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client entrypoint. This is where the extracted Augustus systems will be
 * wired in:
 *
 * <ul>
 *   <li>NewGUI — the main menu of the client, opened with RShift;</li>
 *   <li>core systems extracted from Augustus 1.8.9: Rotation, PlaceBlock,
 *       Clicker, Switch, ...;</li>
 *   <li>the full Scaffold module with its settings.</li>
 * </ul>
 */
public class AugustusNextGenClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		AugustusNextGen.LOGGER.info("{} client initializing", AugustusNextGen.NAME);
	}
}
