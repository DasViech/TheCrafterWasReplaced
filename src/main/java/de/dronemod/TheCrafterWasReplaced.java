package de.dronemod;

import de.dronemod.entity.ModEntityTypes;

import de.dronemod.item.ModItems;
import de.dronemod.scripting.ScriptManager;
import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TheCrafterWasReplaced implements ModInitializer {
	public static final String MOD_ID = "drone-mod";
	private static ScriptManager scriptManager;

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		scriptManager = new ScriptManager();
		ModEntityTypes.initialize();
		ModItems.initialize();
		DroneCommands.register();

		LOGGER.info("Hello Fabric world!");
	}

	public static ScriptManager getScriptManager() {
		return scriptManager;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
