package com.donationfx;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Turns a chat line such as "Steve paid you $5M" into a name + amount. */
final class PaymentParser {
	/**
	 * Matches "Name paid you $5M" (also "$ 5M", "$1,500,000", "$2.5k").
	 * Only up to 6 symbol characters may come before the name (for things like "» "),
	 * so a normal player chat line like "Rank Bob: Steve paid you $5M" is NOT accepted.
	 */
	private static final Pattern DEFAULT = Pattern.compile(
		"^[^A-Za-z0-9.]{0,6}(\\.?[A-Za-z0-9_]{1,24}) paid you \\$\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*([KkMmBbTt])?(?![A-Za-z])",
		Pattern.CASE_INSENSITIVE);

	private static Pattern custom;

	private PaymentParser() {
	}

	record Payment(String name, double amount) {
	}

	/** Re-reads FxConfig.customPattern. */
	static void refreshCustomPattern() {
		custom = null;
		String s = FxConfig.customPattern;
		if (s == null || s.isBlank()) {
			return;
		}
		try {
			Pattern p = Pattern.compile(s, Pattern.CASE_INSENSITIVE);
			if (p.matcher("").groupCount() < 2) {
				DonationFxClient.LOGGER.warn("custom_pattern needs at least 2 groups (name, number). Using the default pattern.");
				return;
			}
			custom = p;
		} catch (PatternSyntaxException e) {
			DonationFxClient.LOGGER.warn("custom_pattern is not a valid regex: {}", e.getDescription());
		}
	}

	/** Returns the payment, or null if the line is not "someone paid you money". */
	static Payment parse(String line) {
		if (line == null || line.isEmpty()) {
			return null;
		}
		Pattern pattern = custom != null ? custom : DEFAULT;
		Matcher m = pattern.matcher(line.strip());
		boolean found = m.find();
		if (!found) {
			return null;
		}
		String name = m.group(1);
		String number = m.group(2);
		String suffix = m.groupCount() >= 3 ? m.group(3) : null;
		if (name == null || number == null) {
			return null;
		}
		double amount = Money.parse(number, suffix);
		if (Double.isNaN(amount) || amount <= 0) {
			return null;
		}
		return new Payment(name, amount);
	}
}
