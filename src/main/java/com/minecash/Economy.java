package com.minecash;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-side money and prices. Saved to minecash.json inside the world folder. */
public final class Economy {
	public static final long MAX = 1_000_000_000_000_000L;
	public static final String ENCHANTED = "Enchanted";

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static class Data {
		/** player UUID -> balance */
		Map<String, Long> balances = new HashMap<>();
		/** item id -> {buy, sell}; -1 means not available */
		Map<String, long[]> prices = new HashMap<>();
		/** enchanted entry key -> buy price */
		Map<String, Long> enchantedPrices = new HashMap<>();
	}

	private static Data data = new Data();
	private static Path file;
	private static MinecraftServer loadedServer;
	private static List<Payloads.Entry> cache;

	private Economy() {}

	// ---- loading / saving ----

	/** Loads this world's data the first time it is needed (safe to call often). */
	public static synchronized void use(MinecraftServer server) {
		if (loadedServer == server) return;
		loadedServer = server;
		cache = null;
		data = new Data();
		file = server.getSavePath(WorldSavePath.ROOT).resolve("minecash.json");
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				Data loaded = GSON.fromJson(reader, Data.class);
				if (loaded != null) {
					if (loaded.balances == null) loaded.balances = new HashMap<>();
					if (loaded.prices == null) loaded.prices = new HashMap<>();
					if (loaded.enchantedPrices == null) loaded.enchantedPrices = new HashMap<>();
					data = loaded;
				}
			} catch (Exception e) {
				Minecash.LOGGER.error("Could not read minecash.json, starting empty", e);
			}
		}
	}

	public static synchronized void unload() {
		save();
		loadedServer = null;
		cache = null;
	}

	public static synchronized void save() {
		if (file == null) return;
		try {
			Files.writeString(file, GSON.toJson(data), StandardCharsets.UTF_8);
		} catch (Exception e) {
			Minecash.LOGGER.error("Could not save minecash.json", e);
		}
	}

	// ---- balances ----

	public static synchronized long getBalance(UUID id) {
		return data.balances.getOrDefault(id.toString(), 0L);
	}

	public static synchronized long set(UUID id, long amount) {
		long clamped = Math.max(0, Math.min(MAX, amount));
		data.balances.put(id.toString(), clamped);
		save();
		return clamped;
	}

	/** Adds (or subtracts, if negative) and clamps to 0..MAX. Returns the new balance. */
	public static synchronized long add(UUID id, long delta) {
		return set(id, getBalance(id) + delta);
	}

	/** Takes money if the player has enough. */
	public static synchronized boolean take(UUID id, long amount) {
		if (getBalance(id) < amount) return false;
		set(id, getBalance(id) - amount);
		return true;
	}

	// ---- prices ----

	public static synchronized void setPrice(String itemId, long buy, long sell) {
		data.prices.put(itemId, new long[] {buy, sell});
		cache = null;
		save();
	}

	public static synchronized void resetPrice(String itemId) {
		data.prices.remove(itemId);
		cache = null;
		save();
	}

	public static synchronized void setEnchantedPrice(String key, long buy) {
		data.enchantedPrices.put(key, buy);
		cache = null;
		save();
	}

	private static boolean itemExists(String id) {
		Identifier parsed = Identifier.tryParse(id);
		return parsed != null && Registries.ITEM.containsId(parsed);
	}

	/** The full shop list: defaults with any admin overrides applied. */
	public static synchronized List<Payloads.Entry> catalog() {
		if (cache != null) return cache;
		List<Payloads.Entry> out = new ArrayList<>();
		Set<String> seen = new HashSet<>();

		for (ShopDefaults.Plain p : ShopDefaults.PLAIN) {
			if (!itemExists(p.id())) continue;
			long buy = p.buy();
			long sell = p.sell();
			long[] override = data.prices.get(p.id());
			if (override != null && override.length == 2) {
				buy = override[0];
				sell = override[1];
			}
			seen.add(p.id());
			out.add(new Payloads.Entry(p.id(), p.id(), "", p.category(), "", buy, sell));
		}

		// items an admin priced that are not in the defaults
		for (Map.Entry<String, long[]> e : data.prices.entrySet()) {
			if (seen.contains(e.getKey()) || !itemExists(e.getKey())) continue;
			long[] v = e.getValue();
			if (v == null || v.length != 2) continue;
			out.add(new Payloads.Entry(e.getKey(), e.getKey(), "", "Custom", "", v[0], v[1]));
		}

		for (ShopDefaults.Variant v : ShopDefaults.VARIANTS) {
			if (!itemExists(v.itemId())) continue;
			out.add(new Payloads.Entry("var:" + v.key(), v.itemId(), v.title(), "Misc", v.data(), v.buy(), -1));
		}

		for (ShopDefaults.Ench en : ShopDefaults.ENCHANTED) {
			if (!itemExists(en.itemId())) continue;
			Long override = data.enchantedPrices.get(en.key());
			long buy = override != null ? override : en.buy();
			out.add(new Payloads.Entry("ench:" + en.key(), en.itemId(), en.title(), ENCHANTED, en.enchants(), buy, -1));
		}

		cache = out;
		return out;
	}

	public static Payloads.Entry findEntry(String key) {
		for (Payloads.Entry e : catalog()) {
			if (e.key().equals(key)) return e;
		}
		return null;
	}

	public static boolean isEnchanted(Payloads.Entry e) {
		return ENCHANTED.equals(e.category());
	}
}
