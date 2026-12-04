package com.donationfx;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Settings, saved in .minecraft/config/donation_fx.properties (you can edit it with Notepad). */
final class FxConfig {
	private static final double[] DEFAULT_THRESHOLDS = {100_000, 1_000_000, 100_000_000, 1_000_000_000};

	/** Master switch for reacting to chat payments. */
	static boolean enabled = true;
	/** Play sounds. */
	static boolean sound = true;
	/** Confetti, coins, fireworks, screen flash and glow. The card itself always shows. */
	static boolean effects = true;
	/** Payments smaller than this are ignored. */
	static double minAmount = 0;
	/** Size of the card (0.5 = half size, 2 = double size). */
	static float scale = 1.0f;
	/** Distance of the card from the top of the screen, in GUI pixels. */
	static int yOffset = 14;
	/** Optional own chat pattern (Java regex): group 1 = name, group 2 = number, group 3 = K/M/B suffix. */
	static String customPattern = "";
	/** Writes chat lines containing the word "paid" that were NOT understood to logs/latest.log. */
	static boolean debug = false;
	/** Dollar limits where RARE, EPIC, LEGENDARY and MYTHIC start. */
	static double[] thresholds = DEFAULT_THRESHOLDS.clone();

	private FxConfig() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("donation_fx.properties");
	}

	static void load() {
		Properties p = new Properties();
		Path f = file();
		if (Files.exists(f)) {
			try (Reader r = Files.newBufferedReader(f)) {
				p.load(r);
			} catch (IOException e) {
				DonationFxClient.LOGGER.warn("Could not read {}: {}", f, e.toString());
			}
		}
		enabled = bool(p, "enabled", true);
		sound = bool(p, "sound", true);
		effects = bool(p, "effects", true);
		debug = bool(p, "debug", false);
		minAmount = amount(p, "min_amount", 0);
		scale = Math.max(0.5f, Math.min(2.0f, (float) number(p, "scale", 1.0)));
		yOffset = (int) Math.max(0, Math.min(400, number(p, "y_offset", 14)));
		customPattern = p.getProperty("custom_pattern", "").trim();

		double[] t = {
			amount(p, "tier_rare_from", DEFAULT_THRESHOLDS[0]),
			amount(p, "tier_epic_from", DEFAULT_THRESHOLDS[1]),
			amount(p, "tier_legendary_from", DEFAULT_THRESHOLDS[2]),
			amount(p, "tier_mythic_from", DEFAULT_THRESHOLDS[3])
		};
		boolean ascending = t[0] > 0 && t[0] < t[1] && t[1] < t[2] && t[2] < t[3];
		thresholds = ascending ? t : DEFAULT_THRESHOLDS.clone();

		PaymentParser.refreshCustomPattern();
		save(); // writes the file with every option so it is easy to find and edit
	}

	static void save() {
		Properties p = new Properties();
		p.setProperty("enabled", String.valueOf(enabled));
		p.setProperty("sound", String.valueOf(sound));
		p.setProperty("effects", String.valueOf(effects));
		p.setProperty("debug", String.valueOf(debug));
		p.setProperty("min_amount", Money.compact(minAmount, false).replace("$", ""));
		p.setProperty("scale", String.valueOf(scale));
		p.setProperty("y_offset", String.valueOf(yOffset));
		p.setProperty("custom_pattern", customPattern);
		p.setProperty("tier_rare_from", Money.compact(thresholds[0], false).replace("$", ""));
		p.setProperty("tier_epic_from", Money.compact(thresholds[1], false).replace("$", ""));
		p.setProperty("tier_legendary_from", Money.compact(thresholds[2], false).replace("$", ""));
		p.setProperty("tier_mythic_from", Money.compact(thresholds[3], false).replace("$", ""));
		try (Writer w = Files.newBufferedWriter(file())) {
			p.store(w, "Donation FX settings. Amounts can be written like 250k, 1m, 2.5b. Restart the game or use /donationfx reload after editing.");
		} catch (IOException e) {
			DonationFxClient.LOGGER.warn("Could not save config: {}", e.toString());
		}
	}

	private static boolean bool(Properties p, String key, boolean def) {
		String v = p.getProperty(key);
		return v == null ? def : Boolean.parseBoolean(v.trim());
	}

	private static double number(Properties p, String key, double def) {
		String v = p.getProperty(key);
		if (v == null) {
			return def;
		}
		try {
			return Double.parseDouble(v.trim());
		} catch (NumberFormatException e) {
			return def;
		}
	}

	private static double amount(Properties p, String key, double def) {
		String v = p.getProperty(key);
		if (v == null) {
			return def;
		}
		double parsed = Money.parse(v);
		return Double.isNaN(parsed) ? def : parsed;
	}
}
