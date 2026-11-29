package com.deep3.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

public class AnmolBannerClient implements ClientModInitializer {
	public static final String MOD_ID = "anmol-banner";

	@Override
	public void onInitializeClient() {
		// Restart the slide animation every time you join a world/server.
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> BannerRenderer.restart());

		// Draw our strip on top of the vanilla HUD.
		HudElementRegistry.attachElementAfter(
			VanillaHudElements.MISC_OVERLAYS,
			Identifier.fromNamespaceAndPath(MOD_ID, "banner"),
			BannerRenderer::render
		);
	}
}
