
package de.dronemod.client;

import de.dronemod.client.renderer.DroneEntityRenderer;
import de.dronemod.client.screen.DroneScreen;
import de.dronemod.entity.DroneEntity;
import de.dronemod.entity.ModEntityTypes;
import de.dronemod.network.RunDroneScriptPayload;
import de.dronemod.registry.ModMenuTypes;
import de.dronemod.scripting.ScriptManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class TheCrafterWasReplacedClient implements ClientModInitializer {

	private static ScriptManager scriptManager;

	@Override
	public void onInitializeClient() {
		scriptManager = new ScriptManager();
		EntityRenderers.register(
				ModEntityTypes.DRONE,
				DroneEntityRenderer::new
		);
		MenuScreens.register(
				ModMenuTypes.DRONE_MENU,
				DroneScreen::new
		);
	}

	public static ScriptManager getScriptManager() {
		return scriptManager;
	}

	public static void sendDroneScript(DroneEntity drone, String source) {
		ClientPlayNetworking.send(
				new RunDroneScriptPayload(drone.getId(), source)
		);
	}

}
