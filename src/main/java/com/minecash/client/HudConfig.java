package com.minecash.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.minecash.Minecash;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** The player's HUD look. Saved to config/minecash.json. */
public final class HudConfig {
	public static final String[] CORNER_NAMES = {"Top Left", "Top Right", "Bottom Left", "Bottom Right"};
	public static final String[] COLOR_NAMES = {"Gold", "White", "Green", "Aqua", "Pink", "Red"};
	public static final int[] COLORS = {0xFFFFD84A, 0xFFFFFFFF, 0xFF5EE08A, 0xFF55E6F2, 0xFFFF8AD8, 0xFFFF6B6B};

	public boolean enabled = true;
	/** 0 top-left, 1 top-right, 2 bottom-left, 3 bottom-right */
	public int corner = 0;
	public int offsetX = 6;
	public int offsetY = 6;
	public int colorIndex = 0;
	/** 0 = full number (1,234,567), 1 = compact (1.2M) */
	public int style = 0;
	public boolean background = true;
	public boolean label = true;
	public boolean icon = true;

	/** Menu settings: play sounds, and which tab the menu opens on (0 Buy, 1 Sell, 2 Enchanted). */
	public boolean sounds = true;
	public int startTab = 0;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static HudConfig instance;

	public static HudConfig get() {
		if (instance == null) instance = load();
		return instance;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("minecash.json");
	}

	private static HudConfig load() {
		Path p = path();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
				HudConfig c = GSON.fromJson(r, HudConfig.class);
				if (c != null) {
					c.sanitize();
					return c;
				}
			} catch (Exception e) {
				Minecash.LOGGER.warn("Could not read minecash.json, using defaults", e);
			}
		}
		return new HudConfig();
	}

	private void sanitize() {
		corner = Math.floorMod(corner, CORNER_NAMES.length);
		colorIndex = Math.floorMod(colorIndex, COLORS.length);
		style = style == 1 ? 1 : 0;
		startTab = Math.floorMod(startTab, 3);
		offsetX = Math.max(0, Math.min(600, offsetX));
		offsetY = Math.max(0, Math.min(600, offsetY));
	}

	public void save() {
		try {
			Files.writeString(path(), GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (Exception e) {
			Minecash.LOGGER.warn("Could not save minecash.json", e);
		}
	}

	public void resetToDefaults() {
		HudConfig d = new HudConfig();
		enabled = d.enabled;
		corner = d.corner;
		offsetX = d.offsetX;
		offsetY = d.offsetY;
		colorIndex = d.colorIndex;
		style = d.style;
		background = d.background;
		label = d.label;
		icon = d.icon;
	}
}
