package com.donationfx;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

/**
 * Donation FX - client-side only.
 * It listens to the chat lines the server already sends you ("Steve paid you $5M")
 * and shows an animated card with confetti, coins, fireworks and sounds.
 */
public class DonationFxClient implements ClientModInitializer {
	public static final String MOD_ID = "donation_fx";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		FxConfig.load();

		// 1) draw our animations on top of the HUD
		HudElementRegistry.addLast(
			Identifier.fromNamespaceAndPath(MOD_ID, "overlay"),
			AnimationManager.get()::extractRenderState);

		// 2) watch server (system) messages. Normal player chat is NOT used, so nobody can fake a payment by typing it.
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay || !FxConfig.enabled) {
				return; // overlay = the action bar; payments also show in chat, so we only use chat to avoid doubles
			}
			String line = message.getString();
			PaymentParser.Payment payment = PaymentParser.parse(line);
			if (payment == null) {
				if (FxConfig.debug && line.toLowerCase(Locale.ROOT).contains("paid")) {
					LOGGER.info("[debug] not recognised as a payment: {}", line);
				}
				return;
			}
			if (payment.amount() < FxConfig.minAmount) {
				return;
			}
			AnimationManager.get().submit(payment.name(), payment.amount());
		});

		// 3) /donationfx and /dfx
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> FxCommands.register(dispatcher));

		LOGGER.info("Donation FX loaded. Type /dfx in game for help.");
	}
}
