package com.donationfx;

import java.util.List;
import java.util.Locale;
import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** One donation card on screen, plus the sounds and effects that belong to it. */
final class DonationAlert {
	/** Card size in GUI pixels (before the "scale" setting). */
	static final int W = 212;
	static final int H = 50;

	private static final long SLIDE_IN_MS = 550;
	private static final long COUNT_START_MS = 350;
	private static final long COUNT_MS = 1400;
	private static final long FADE_OUT_MS = 500;
	private static final int GOLD = 0xFFFFE066;

	private static final String ORB = "entity.experience_orb.pickup";
	private static final String LEVELUP = "entity.player.levelup";
	private static final String TOAST = "ui.toast.challenge_complete";
	private static final String LAUNCH = "entity.firework_rocket.launch";
	private static final String BLAST = "entity.firework_rocket.blast";
	private static final String TWINKLE = "entity.firework_rocket.twinkle";

	private record TimedSound(long at, String id, float pitch, int layers) {
	}

	final String name;
	final double amount;
	final Tier tier;
	private final int avatarColor;
	private final String letter;
	private final List<TimedSound> sounds;
	private final Random rng = new Random();

	long startMs = -1;
	/** Current top position of the card (smoothly moves when other cards finish). */
	float y;

	private int soundIndex;
	private int fireworksDone;
	private long nextFireworkAt = 500;
	private long nextTickAt = COUNT_START_MS;
	private long nextStarAt = 300;
	private float coinAccumulator;

	DonationAlert(String name, double amount) {
		this.name = name;
		this.amount = amount;
		this.tier = Tier.of(amount);
		String clean = name.startsWith(".") && name.length() > 1 ? name.substring(1) : name;
		this.letter = clean.isEmpty() ? "?" : clean.substring(0, 1).toUpperCase(Locale.ROOT);
		int hash = Math.abs(clean.hashCode() % 360);
		this.avatarColor = Gfx.hsv(hash / 360f, 0.55f, 0.62f);
		this.sounds = soundsFor(tier);
	}

	private static List<TimedSound> soundsFor(Tier tier) {
		return switch (tier) {
			case COMMON -> List.of(
				new TimedSound(0, ORB, 1.1f, 2),
				new TimedSound(140, ORB, 1.45f, 2));
			case RARE -> List.of(
				new TimedSound(0, LEVELUP, 1.4f, 2),
				new TimedSound(180, ORB, 1.6f, 2));
			case EPIC -> List.of(
				new TimedSound(0, TOAST, 1.0f, 2),
				new TimedSound(350, BLAST, 1.0f, 1),
				new TimedSound(520, TWINKLE, 1.1f, 2));
			case LEGENDARY -> List.of(
				new TimedSound(0, TOAST, 1.0f, 3),
				new TimedSound(250, LAUNCH, 1.0f, 2),
				new TimedSound(700, BLAST, 0.9f, 2),
				new TimedSound(850, TWINKLE, 1.0f, 2),
				new TimedSound(1000, LEVELUP, 0.8f, 2),
				new TimedSound(1500, BLAST, 1.1f, 2));
			case MYTHIC -> List.of(
				new TimedSound(0, TOAST, 0.9f, 3),
				new TimedSound(250, LAUNCH, 1.0f, 2),
				new TimedSound(700, BLAST, 0.9f, 2),
				new TimedSound(850, TWINKLE, 1.0f, 2),
				new TimedSound(1000, LEVELUP, 0.8f, 3),
				new TimedSound(1500, BLAST, 1.1f, 2),
				new TimedSound(1900, BLAST, 0.8f, 2),
				new TimedSound(2200, TWINKLE, 1.2f, 2),
				new TimedSound(2500, LEVELUP, 1.2f, 3),
				new TimedSound(3200, BLAST, 1.0f, 2));
		};
	}

	long totalMs() {
		return (long) (tier.seconds * 1000f);
	}

	long elapsed(long now) {
		return startMs < 0 ? 0 : now - startMs;
	}

	boolean finished(long now) {
		return startMs >= 0 && now - startMs >= totalMs();
	}

	/** Called once when the card begins to show. */
	void start(long now, float startY, ParticleSystem particles, int screenW) {
		this.startMs = now;
		this.y = startY;
		if (FxConfig.effects) {
			particles.confettiBurst(screenW / 2f, startY + H * FxConfig.scale / 2f, tier.confetti, tier.color(0));
		}
	}

	/** Called every frame: plays sounds on schedule and spawns effects. */
	void update(long now, float dt, ParticleSystem particles, int screenW, int screenH) {
		long t = now - startMs;

		while (soundIndex < sounds.size() && t >= sounds.get(soundIndex).at()) {
			TimedSound s = sounds.get(soundIndex++);
			Sfx.play(s.id(), s.pitch(), s.layers());
		}

		// little rising "tick tick tick" while the number counts up
		if (tier.atLeast(Tier.RARE) && t >= nextTickAt && t <= COUNT_START_MS + COUNT_MS) {
			float progress = (float) (t - COUNT_START_MS) / COUNT_MS;
			Sfx.play(ORB, 0.7f + 1.3f * progress, 1);
			nextTickAt += 100;
		}

		if (!FxConfig.effects) {
			return;
		}

		if (fireworksDone < tier.fireworks && t >= nextFireworkAt) {
			float x = screenW * (0.15f + rng.nextFloat() * 0.7f);
			float toY = screenH * (0.12f + rng.nextFloat() * 0.30f);
			int color = tier.rainbow ? Gfx.hsv(rng.nextFloat(), 0.7f, 1f) : tier.color;
			particles.rocket(x, screenH + 10f, toY, color, 36 + rng.nextInt(24));
			fireworksDone++;
			nextFireworkAt += 650 + rng.nextInt(400);
		}

		if (tier.coinsPerSecond > 0 && t > 300 && t < totalMs() - 900) {
			coinAccumulator += tier.coinsPerSecond * dt;
			while (coinAccumulator >= 1f) {
				coinAccumulator -= 1f;
				particles.coin(rng.nextFloat() * screenW, -6f, 200f + rng.nextFloat() * 140f);
			}
		}

		if (t >= nextStarAt && t < totalMs() - 400) {
			float scale = FxConfig.scale;
			float x = screenW / 2f + (rng.nextFloat() - 0.5f) * (W + 14) * scale;
			float sy = y + rng.nextFloat() * H * scale;
			particles.star(x, sy, tier.color(t));
			nextStarAt += 90 + rng.nextInt(110);
		}
	}

	/** Draws the card. */
	void draw(GuiGraphicsExtractor g, Font font, long now, int screenW) {
		long t = now - startMs;
		long total = totalMs();

		float in = Gfx.easeOutBack(Gfx.clamp01(t / (float) SLIDE_IN_MS));
		float out = Gfx.clamp01((t - (total - FADE_OUT_MS)) / (float) FADE_OUT_MS);
		float fade = 1f - Gfx.easeInCubic(out);
		if (fade <= 0.01f) {
			return;
		}
		float scale = FxConfig.scale;
		float slide = (1f - in) * -(H + 30f) - out * 28f;
		boolean big = tier.atLeast(Tier.LEGENDARY);
		float shake = (FxConfig.effects && big && t < 700) ? (float) Math.sin(t * 0.09) * 3f * (1f - t / 700f) : 0f;
		int color = tier.color(t);

		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(screenW / 2f + shake * scale, y + slide * scale);
		pose.scale(scale);

		int x0 = -W / 2;

		// pulsing glow rings around the card
		if (FxConfig.effects && tier.atLeast(Tier.RARE)) {
			float pulse = 0.5f + 0.5f * (float) Math.sin(t * 0.008);
			for (int i = 0; i < 4; i++) {
				int e = 1 + i * 2 + Math.round(pulse * 2f);
				float a = fade * (0.30f - i * 0.07f) * (0.6f + 0.4f * pulse);
				g.outline(x0 - e, -e, W + 2 * e, H + 2 * e, Gfx.alpha(color, a));
			}
		}

		// card body
		g.fill(x0, 0, x0 + W, H, Gfx.alpha(0xF00D0F18, fade));
		g.fillGradient(x0, 0, x0 + W, H, Gfx.alpha(color, fade * 0.28f), Gfx.alpha(color, 0f));
		g.outline(x0, 0, W, H, Gfx.alpha(color, fade * 0.95f));
		g.fill(x0, 0, x0 + 3, H, Gfx.alpha(color, fade));

		// avatar (coloured square with the donor's first letter)
		int ax = x0 + 10;
		int ay = 8;
		g.fill(ax, ay, ax + 32, ay + 32, Gfx.alpha(avatarColor, fade));
		g.fillGradient(ax, ay, ax + 32, ay + 32, Gfx.alpha(0xFFFFFFFF, fade * 0.18f), Gfx.alpha(0xFF000000, fade * 0.35f));
		g.outline(ax - 1, ay - 1, 34, 34, Gfx.alpha(color, fade * 0.9f));
		pose.pushMatrix();
		pose.translate(ax + 16f, ay + 16f);
		pose.scale(2f);
		g.centeredText(font, letter, 0, -font.lineHeight / 2, Gfx.alpha(0xFFFFFFFF, fade));
		pose.popMatrix();

		// texts
		int tx = ax + 32 + 10;
		String shortName = name.length() > 18 ? name.substring(0, 17) + "." : name;
		float countProgress = Gfx.easeOutCubic(Gfx.clamp01((t - COUNT_START_MS) / (float) COUNT_MS));
		String amountText = Money.compact(amount * countProgress, countProgress < 1f);
		long doneAt = COUNT_START_MS + COUNT_MS;
		float afterCount = Gfx.clamp01((t - doneAt) / 350f);
		int amountColor = t < doneAt ? GOLD : Gfx.mix(0xFFFFFFFF, GOLD, afterCount);
		float amountScale = 1.5f + (t >= doneAt && afterCount < 1f ? 0.25f * (1f - afterCount) : 0f);

		if (fade > 0.06f) {
			g.text(font, tier.label, tx, 7, Gfx.alpha(color, fade), true);
			g.text(font, shortName, tx, 18, Gfx.alpha(0xFFFFFFFF, fade), true);
			pose.pushMatrix();
			pose.translate(tx, 29f);
			pose.scale(amountScale);
			g.text(font, amountText, 0, 0, Gfx.alpha(amountColor, fade), true);
			pose.popMatrix();
		}

		// shimmer sweep
		if (FxConfig.effects) {
			long st = t - 300;
			if (st >= 0) {
				float p = big ? (st % 2600) / 1100f : st / 1100f;
				if (p <= 1f) {
					int cx = x0 - 20 + Math.round(p * (W + 40));
					for (int d = -14; d <= 14; d++) {
						int px = cx + d;
						if (px <= x0 || px >= x0 + W - 1) {
							continue;
						}
						float a = (1f - Math.abs(d) / 14f) * 0.30f * fade;
						g.fill(px, 1, px + 1, H - 1, Gfx.alpha(0xFFFFFFFF, a));
					}
				}
			}
		}

		// time-left bar
		float remaining = 1f - Gfx.clamp01((float) t / total);
		g.fill(x0 + 3, H - 3, x0 + 3 + Math.round((W - 6) * remaining), H - 1, Gfx.alpha(color, fade * 0.85f));

		pose.popMatrix();
	}
}
