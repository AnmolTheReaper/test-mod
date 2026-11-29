package com.deep3.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.resources.Identifier;

public class AnmolBannerClient implements ClientModInitializer {
	public static final String MOD_ID = "anmol-banner";

	@Override
	public void onInitializeClient() {
		// Slide the strip in again every time you join a world/server.
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> BannerRenderer.restart());

		// Always-on strip while playing (HUD).
		HudElementRegistry.attachElementAfter(
			VanillaHudElements.MISC_OVERLAYS,
			Identifier.fromNamespaceAndPath(MOD_ID, "banner"),
			BannerRenderer::render
		);

		// Also draw it on every screen (pause menu, inventory, chat, title screen...)
		// and make it clickable there, because the mouse cursor is only free on screens.
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			ScreenEvents.afterExtract(screen).register(
				(s, graphics, mouseX, mouseY, tickDelta) -> BannerRenderer.renderOnScreen(graphics, mouseX, mouseY)
			);
			ScreenMouseEvents.allowMouseClick(screen).register(
				(s, event) -> BannerRenderer.allowClick(event.x(), event.y(), event.button())
			);
		});
	}
}
