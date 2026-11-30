package com.minecash;

import java.util.List;

/**
 * The built-in price list. Admins can override any of these in game with
 * /minecash price ... (overrides are saved with the world).
 * Buy prices are roughly the ingredient value; sell prices are about half.
 */
public final class ShopDefaults {
	private ShopDefaults() {}

	/** A normal item. buy/sell of -1 means not available. */
	public record Plain(String id, String category, long buy, long sell) {}

	/** An enchanted item given with preset enchantments. */
	public record Ench(String key, String itemId, String title, String enchants, long buy) {}

	private static Plain p(String id, String category, long buy, long sell) {
		return new Plain("minecraft:" + id, category, buy, sell);
	}

	public static final List<Plain> PLAIN = List.of(
		// Resources
		p("coal", "Resources", 3, 1),
		p("copper_ingot", "Resources", 4, 2),
		p("iron_ingot", "Resources", 10, 5),
		p("gold_ingot", "Resources", 15, 7),
		p("redstone", "Resources", 3, 1),
		p("lapis_lazuli", "Resources", 3, 1),
		p("quartz", "Resources", 4, 2),
		p("amethyst_shard", "Resources", 6, 3),
		p("diamond", "Resources", 80, 40),
		p("emerald", "Resources", 60, 30),
		p("ancient_debris", "Resources", 250, 120),
		p("netherite_ingot", "Resources", 900, 450),

		// Blocks
		p("oak_log", "Blocks", 4, 2),
		p("stone", "Blocks", 2, 1),
		p("sand", "Blocks", 2, 1),
		p("glass", "Blocks", 3, 1),
		p("tnt", "Blocks", 40, 15),
		p("obsidian", "Blocks", 40, 20),
		p("iron_block", "Blocks", 90, 45),
		p("gold_block", "Blocks", 135, 65),
		p("emerald_block", "Blocks", 540, 270),
		p("diamond_block", "Blocks", 720, 360),

		// Food
		p("apple", "Food", 4, 2),
		p("bread", "Food", 6, 3),
		p("cooked_beef", "Food", 8, 4),
		p("golden_carrot", "Food", 20, 10),
		p("golden_apple", "Food", 150, 70),
		p("enchanted_golden_apple", "Food", 1500, 700),

		// Tools
		p("iron_pickaxe", "Tools", 35, 17),
		p("iron_axe", "Tools", 35, 17),
		p("diamond_pickaxe", "Tools", 250, 125),
		p("diamond_axe", "Tools", 250, 125),
		p("diamond_shovel", "Tools", 90, 45),
		p("netherite_pickaxe", "Tools", 1200, 600),
		p("netherite_axe", "Tools", 1200, 600),
		p("netherite_shovel", "Tools", 1000, 500),

		// Armor
		p("iron_helmet", "Armor", 55, 27),
		p("iron_chestplate", "Armor", 85, 42),
		p("iron_leggings", "Armor", 75, 37),
		p("iron_boots", "Armor", 45, 22),
		p("diamond_helmet", "Armor", 410, 205),
		p("diamond_chestplate", "Armor", 650, 325),
		p("diamond_leggings", "Armor", 570, 285),
		p("diamond_boots", "Armor", 330, 165),
		p("shield", "Armor", 30, 15),
		p("elytra", "Armor", 2000, 1000),
		p("totem_of_undying", "Armor", 800, 400),

		// Combat
		p("iron_sword", "Combat", 25, 12),
		p("diamond_sword", "Combat", 170, 85),
		p("netherite_sword", "Combat", 1100, 550),
		p("bow", "Combat", 25, 12),
		p("arrow", "Combat", 2, 1),
		p("trident", "Combat", 600, 300),
		p("mace", "Combat", 2000, 1000),

		// Misc
		p("bone", "Misc", 2, 1),
		p("string", "Misc", 2, 1),
		p("slime_ball", "Misc", 5, 2),
		p("gunpowder", "Misc", 5, 2),
		p("firework_rocket", "Misc", 8, 4),
		p("wind_charge", "Misc", 15, 7),
		p("blaze_rod", "Misc", 20, 10),
		p("ender_pearl", "Misc", 25, 12),
		p("experience_bottle", "Misc", 30, 15),
		p("name_tag", "Misc", 60, 30),
		p("saddle", "Misc", 80, 40),
		p("shulker_shell", "Misc", 100, 50),
		p("ender_chest", "Misc", 150, 75),
		p("nether_star", "Misc", 1500, 750),
		p("beacon", "Misc", 5000, 2500)
	);

	private static Ench e(String key, String item, String title, String enchants, long buy) {
		return new Ench(key, "minecraft:" + item, title, enchants, buy);
	}

	public static final List<Ench> ENCHANTED = List.of(
		e("sword", "diamond_sword", "Ultimate Sword",
			"minecraft:sharpness=5;minecraft:unbreaking=3;minecraft:mending=1;minecraft:looting=3;minecraft:fire_aspect=2", 900),
		e("pickaxe", "diamond_pickaxe", "Ultimate Pickaxe",
			"minecraft:efficiency=5;minecraft:unbreaking=3;minecraft:fortune=3;minecraft:mending=1", 900),
		e("axe", "diamond_axe", "Ultimate Axe",
			"minecraft:efficiency=5;minecraft:sharpness=5;minecraft:unbreaking=3;minecraft:mending=1", 850),
		e("helmet", "diamond_helmet", "Ultimate Helmet",
			"minecraft:protection=4;minecraft:unbreaking=3;minecraft:mending=1;minecraft:respiration=3;minecraft:aqua_affinity=1", 700),
		e("chestplate", "diamond_chestplate", "Ultimate Chestplate",
			"minecraft:protection=4;minecraft:unbreaking=3;minecraft:mending=1", 900),
		e("leggings", "diamond_leggings", "Ultimate Leggings",
			"minecraft:protection=4;minecraft:unbreaking=3;minecraft:mending=1", 800),
		e("boots", "diamond_boots", "Ultimate Boots",
			"minecraft:protection=4;minecraft:unbreaking=3;minecraft:mending=1;minecraft:feather_falling=4", 750),
		e("bow", "bow", "Ultimate Bow",
			"minecraft:power=5;minecraft:punch=2;minecraft:flame=1;minecraft:unbreaking=3", 600),
		e("rod", "fishing_rod", "Lucky Fishing Rod",
			"minecraft:luck_of_the_sea=3;minecraft:lure=3;minecraft:unbreaking=3;minecraft:mending=1", 400),
		e("netherite_sword", "netherite_sword", "Netherite Ultimate Sword",
			"minecraft:sharpness=5;minecraft:unbreaking=3;minecraft:mending=1;minecraft:looting=3;minecraft:fire_aspect=2", 2400),
		e("netherite_pickaxe", "netherite_pickaxe", "Netherite Ultimate Pickaxe",
			"minecraft:efficiency=5;minecraft:unbreaking=3;minecraft:fortune=3;minecraft:mending=1", 2400),
		e("elytra", "elytra", "Reinforced Elytra",
			"minecraft:unbreaking=3;minecraft:mending=1", 2600),
		e("book_mending", "enchanted_book", "Mending Book",
			"minecraft:mending=1", 500),
		e("book_fortune", "enchanted_book", "Fortune III Book",
			"minecraft:fortune=3", 300),
		e("book_looting", "enchanted_book", "Looting III Book",
			"minecraft:looting=3", 300)
	);

	/** Buy-only Misc variants: firework rockets with longer flight (Flight 1 is the normal rocket above). */
	public record Variant(String key, String itemId, String title, String data, long buy) {}

	public static final List<Variant> VARIANTS = List.of(
		new Variant("fw2", "minecraft:firework_rocket", "Firework Rocket (Flight 2)", "fireworks=2", 16),
		new Variant("fw3", "minecraft:firework_rocket", "Firework Rocket (Flight 3)", "fireworks=3", 24)
	);

	/** Builds the /give argument for an enchanted entry, e.g. minecraft:diamond_sword[enchantments={"minecraft:sharpness":5}]. */
	public static String itemWithEnchants(String itemId, String enchants) {
		if (enchants == null || enchants.isEmpty()) return itemId;
		if (enchants.startsWith("fireworks=")) {
			String n = enchants.substring("fireworks=".length()).trim();
			return itemId + "[fireworks={flight_duration:" + n + "}]";
		}
		StringBuilder levels = new StringBuilder();
		for (String part : enchants.split(";")) {
			String[] kv = part.split("=");
			if (kv.length != 2) continue;
			if (levels.length() > 0) levels.append(',');
			levels.append('"').append(kv[0].trim()).append("\":").append(kv[1].trim());
		}
		String component = itemId.equals("minecraft:enchanted_book") ? "stored_enchantments" : "enchantments";
		return itemId + "[" + component + "={" + levels + "}]";
	}
}
