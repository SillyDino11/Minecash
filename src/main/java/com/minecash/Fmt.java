package com.minecash;

import java.util.Locale;

/** Small formatting helpers shared by the server and client. */
public final class Fmt {
	private Fmt() {}

	public static String plain(long n) {
		return String.format(Locale.ROOT, "%,d", n);
	}

	public static String money(long n) {
		return "$" + plain(n);
	}

	/** 1234 -> 1.2K, 3500000 -> 3.5M. */
	public static String compact(long n) {
		if (n >= 1_000_000_000_000L) return trim(n / 1e12) + "T";
		if (n >= 1_000_000_000L) return trim(n / 1e9) + "B";
		if (n >= 1_000_000L) return trim(n / 1e6) + "M";
		if (n >= 1_000L) return trim(n / 1e3) + "K";
		return Long.toString(n);
	}

	private static String trim(double v) {
		String s = String.format(Locale.ROOT, "%.1f", v);
		return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
	}

	/** "minecraft:fire_aspect" -> "Fire Aspect". */
	public static String niceName(String id) {
		int colon = id.indexOf(':');
		String path = colon >= 0 ? id.substring(colon + 1) : id;
		StringBuilder sb = new StringBuilder();
		for (String part : path.split("_")) {
			if (part.isEmpty()) continue;
			if (sb.length() > 0) sb.append(' ');
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.toString();
	}

	public static String roman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> Integer.toString(n);
		};
	}

	/** "minecraft:sharpness=5;minecraft:mending=1" -> "Sharpness V, Mending I". */
	public static String enchantList(String raw) {
		if (raw == null || raw.isEmpty()) return "";
		StringBuilder sb = new StringBuilder();
		for (String part : raw.split(";")) {
			String[] kv = part.split("=");
			if (kv.length != 2) continue;
			int level;
			try {
				level = Integer.parseInt(kv[1].trim());
			} catch (NumberFormatException e) {
				continue;
			}
			if (sb.length() > 0) sb.append(", ");
			sb.append(niceName(kv[0].trim())).append(' ').append(roman(level));
		}
		return sb.toString();
	}
}
