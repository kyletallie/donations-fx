package com.donationfx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** Keeps the list of donation cards, runs the effects and draws everything on the HUD. */
final class AnimationManager {
	private static final AnimationManager INSTANCE = new AnimationManager();
	private static final int MAX_ACTIVE = 3;
	private static final int MAX_QUEUE = 12;
	private static final int VIGNETTE_WIDTH = 28;

	private final List<DonationAlert> active = new ArrayList<>();
	private final ArrayDeque<DonationAlert> queue = new ArrayDeque<>();
	private final ParticleSystem particles = new ParticleSystem();
	private long lastFrameMs;

	private AnimationManager() {
	}

	static AnimationManager get() {
		return INSTANCE;
	}

	/** Adds a new donation to show. */
	void submit(String name, double amount) {
		if (queue.size() >= MAX_QUEUE) {
			return;
		}
		queue.add(new DonationAlert(name, amount));
	}

	void clear() {
		active.clear();
		queue.clear();
		particles.clear();
	}

	/** This is the HUD element: it runs once per frame. */
	void extractRenderState(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
		long now = Util.getMillis();
		float dt = lastFrameMs == 0 ? 0f : Math.min((now - lastFrameMs) / 1000f, 0.05f);
		lastFrameMs = now;
		if (active.isEmpty() && queue.isEmpty() && particles.isEmpty()) {
			return;
		}

		int sw = g.guiWidth();
		int sh = g.guiHeight();
		Font font = Minecraft.getInstance().font;
		int slotHeight = Math.round(DonationAlert.H * FxConfig.scale) + 8;

		// start waiting cards when there is room
		while (active.size() < MAX_ACTIVE && !queue.isEmpty()) {
			DonationAlert a = queue.poll();
			a.start(now, FxConfig.yOffset + active.size() * slotHeight, particles, sw);
			active.add(a);
		}

		// update, drop finished cards, slide the rest into their slot
		Iterator<DonationAlert> it = active.iterator();
		while (it.hasNext()) {
			DonationAlert a = it.next();
			if (a.finished(now)) {
				it.remove();
				continue;
			}
			a.update(now, dt, particles, sw, sh);
		}
		for (int i = 0; i < active.size(); i++) {
			DonationAlert a = active.get(i);
			float target = FxConfig.yOffset + i * slotHeight;
			a.y += (target - a.y) * Math.min(1f, dt * 10f);
		}
		particles.tick(dt, sw, sh);

		// full-screen effects (behind the cards)
		if (FxConfig.effects) {
			float glow = 0f;
			float flash = 0f;
			int glowColor = 0xFFFFFFFF;
			for (DonationAlert a : active) {
				long t = a.elapsed(now);
				if (a.tier.vignette) {
					float fadeOut = 1f - Gfx.clamp01((t - (a.totalMs() - 700)) / 700f);
					float env = Gfx.clamp01(t / 400f) * fadeOut;
					float pulse = 0.65f + 0.35f * (float) Math.sin(t * 0.006);
					if (env * pulse > glow) {
						glow = env * pulse;
						glowColor = a.tier.color(t);
					}
				}
				if (a.tier.flash && t < 450) {
					float strength = a.tier.atLeast(Tier.LEGENDARY) ? 0.40f : 0.25f;
					flash = Math.max(flash, (1f - t / 450f) * strength);
				}
			}
			if (glow > 0.01f) {
				drawVignette(g, sw, sh, glowColor, glow);
			}
			if (flash > 0.01f) {
				g.fill(0, 0, sw, sh, Gfx.alpha(0xFFFFFFFF, flash));
			}
		}

		for (DonationAlert a : active) {
			a.draw(g, font, now, sw);
		}
		particles.draw(g);
	}

	/** Coloured glow along the edges of the screen, built from thin frames. */
	private static void drawVignette(GuiGraphicsExtractor g, int sw, int sh, int color, float strength) {
		for (int i = 0; i < VIGNETTE_WIDTH; i++) {
			float falloff = 1f - i / (float) VIGNETTE_WIDTH;
			int c = Gfx.alpha(color, strength * 0.55f * falloff * falloff);
			g.fill(i, i, sw - i, i + 1, c);
			g.fill(i, sh - i - 1, sw - i, sh - i, c);
			g.fill(i, i + 1, i + 1, sh - i - 1, c);
			g.fill(sw - i - 1, i + 1, sw - i, sh - i - 1, c);
		}
	}
}
