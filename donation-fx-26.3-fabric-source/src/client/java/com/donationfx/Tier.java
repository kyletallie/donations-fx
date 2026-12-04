package com.donationfx;

/**
 * How big the show is. Bigger donation = bigger tier.
 * The dollar limits for each tier live in the config file (config/donation_fx.properties).
 */
enum Tier {
	//     label                  colour      confetti coins/s fireworks seconds flash  vignette rainbow
	COMMON("DONATION",            0xFF55FF8A, 24,  0,  0, 4.8f, false, false, false),
	RARE("BIG DONATION",          0xFF55C8FF, 50,  0,  0, 5.4f, false, false, false),
	EPIC("EPIC DONATION",         0xFFB566FF, 90,  14, 1, 6.2f, true,  false, false),
	LEGENDARY("LEGENDARY DONATION", 0xFFFFC21F, 160, 34, 3, 7.4f, true,  true,  false),
	MYTHIC("MYTHIC DONATION",     0xFFFF5FA2, 240, 55, 6, 9.0f, true,  true,  true);

	final String label;
	final int color;
	final int confetti;
	final int coinsPerSecond;
	final int fireworks;
	final float seconds;
	final boolean flash;
	final boolean vignette;
	final boolean rainbow;

	Tier(String label, int color, int confetti, int coinsPerSecond, int fireworks, float seconds,
		boolean flash, boolean vignette, boolean rainbow) {
		this.label = label;
		this.color = color;
		this.confetti = confetti;
		this.coinsPerSecond = coinsPerSecond;
		this.fireworks = fireworks;
		this.seconds = seconds;
		this.flash = flash;
		this.vignette = vignette;
		this.rainbow = rainbow;
	}

	boolean atLeast(Tier other) {
		return ordinal() >= other.ordinal();
	}

	/** Colour at a given time (Mythic cycles through the rainbow). */
	int color(long ms) {
		return rainbow ? Gfx.hsv((ms % 3000L) / 3000f, 0.65f, 1f) : color;
	}

	static Tier of(double amount) {
		double[] t = FxConfig.thresholds;
		if (amount >= t[3]) {
			return MYTHIC;
		}
		if (amount >= t[2]) {
			return LEGENDARY;
		}
		if (amount >= t[1]) {
			return EPIC;
		}
		if (amount >= t[0]) {
			return RARE;
		}
		return COMMON;
	}
}
