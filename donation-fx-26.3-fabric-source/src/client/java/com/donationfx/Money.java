package com.donationfx;

import java.util.Locale;
import java.util.regex.Pattern;

/** Reads and prints amounts like 5M, 250k, $1,500,000 or 2.5B. */
final class Money {
	private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?|\\.\\d+");
	private static final String[] UNITS = {"", "K", "M", "B", "T"};

	private Money() {
	}

	/** Parses things the user types, e.g. "5m", "$250k", "1,500,000". Returns NaN if it can't be read. */
	static double parse(String raw) {
		if (raw == null) {
			return Double.NaN;
		}
		String s = raw.trim().replace("$", "").replace(",", "").replace(" ", "");
		if (s.isEmpty()) {
			return Double.NaN;
		}
		char last = s.charAt(s.length() - 1);
		if (Character.isLetter(last)) {
			return parse(s.substring(0, s.length() - 1), String.valueOf(last));
		}
		return parse(s, null);
	}

	/** Parses a number plus an optional K/M/B/T suffix. Returns NaN if it can't be read. */
	static double parse(String number, String suffix) {
		if (number == null) {
			return Double.NaN;
		}
		String n = number.replace(",", "").trim();
		if (!NUMBER.matcher(n).matches()) {
			return Double.NaN;
		}
		double multiplier = 1;
		if (suffix != null && !suffix.isEmpty()) {
			switch (Character.toUpperCase(suffix.charAt(0))) {
				case 'K' -> multiplier = 1e3;
				case 'M' -> multiplier = 1e6;
				case 'B' -> multiplier = 1e9;
				case 'T' -> multiplier = 1e12;
				default -> {
					return Double.NaN;
				}
			}
		}
		try {
			return Double.parseDouble(n) * multiplier;
		} catch (NumberFormatException e) {
			return Double.NaN;
		}
	}

	/**
	 * Short money text such as $2.5M. With fixed=true the decimals never change length
	 * (used while the number is counting up so the text doesn't wobble).
	 */
	static String compact(double value, boolean fixed) {
		double abs = Math.abs(value);
		int unit = 0;
		while (abs >= 1000 && unit < UNITS.length - 1) {
			abs /= 1000;
			unit++;
		}
		if (unit == 0) {
			return "$" + String.format(Locale.ROOT, "%.0f", abs);
		}
		String num = String.format(Locale.ROOT, "%.2f", abs);
		if (!fixed && num.contains(".")) {
			num = num.replaceAll("0+$", "").replaceAll("\\.$", "");
		}
		return "$" + num + UNITS[unit];
	}
}
