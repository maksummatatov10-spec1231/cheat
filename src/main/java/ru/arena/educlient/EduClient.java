package ru.arena.educlient;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared constants for EduClient. The mod is client-only, so there is no common
 * {@code main} entrypoint: everything that touches the game lives in {@code src/client}.
 */
public final class EduClient {
	public static final String MOD_ID = "educlient";
	public static final String MOD_NAME = "EduClient";
	/** Minecraft drop this build targets; shown in the watermark. */
	public static final String TARGET_MC = "26.3";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private EduClient() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
