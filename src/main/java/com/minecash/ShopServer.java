package com.minecash;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.UUID;

/** Server-side handling of buy / sell requests and syncing data to clients. */
public final class ShopServer {
	private static final int MAIN_SLOTS = 36;

	private ShopServer() {}

	// ---- syncing ----

	public static void sendBalance(ServerPlayerEntity player) {
		ServerPlayNetworking.send(player, new Payloads.Balance(Economy.getBalance(player.getUuid())));
	}

	public static void sendCatalog(ServerPlayerEntity player) {
		ServerPlayNetworking.send(player, new Payloads.Catalog(Economy.catalog()));
	}

	public static void syncAll(MinecraftServer server, ServerPlayerEntity player) {
		Economy.use(server);
		sendBalance(player);
		sendCatalog(player);
	}

	public static void sendCatalogToEveryone(MinecraftServer server) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			sendCatalog(p);
		}
	}

	private static void reply(ServerPlayerEntity player, boolean ok, String message) {
		ServerPlayNetworking.send(player, new Payloads.Result(ok, message));
	}

	// ---- actions ----

	public static void handle(MinecraftServer server, ServerPlayerEntity player, Payloads.Action action) {
		Economy.use(server);
		switch (action.type()) {
			case Payloads.Action.REFRESH -> {
				sendBalance(player);
				sendCatalog(player);
			}
			case Payloads.Action.BUY -> buy(server, player, action);
			case Payloads.Action.SELL, Payloads.Action.SELL_ALL -> sell(player, action);
			default -> { }
		}
	}

	private static Item itemOf(String id) {
		Identifier parsed = Identifier.tryParse(id);
		if (parsed == null || !Registries.ITEM.containsId(parsed)) return null;
		return Registries.ITEM.get(parsed);
	}

	private static String nameOf(Payloads.Entry e, Item item) {
		if (!e.title().isEmpty()) return e.title();
		return new ItemStack(item).getName().getString();
	}

	private static void buy(MinecraftServer server, ServerPlayerEntity player, Payloads.Action action) {
		Payloads.Entry e = Economy.findEntry(action.key());
		if (e == null || e.buy() < 0) {
			reply(player, false, "That item is not for sale.");
			return;
		}
		Item item = itemOf(e.itemId());
		if (item == null) {
			reply(player, false, "That item no longer exists.");
			return;
		}

		int qty = Economy.isEnchanted(e) ? 1 : Math.max(1, Math.min(64, action.amount()));
		long cost = e.buy() * qty;
		UUID id = player.getUuid();

		if (Economy.getBalance(id) < cost) {
			reply(player, false, "Not enough Minecash. You need " + Fmt.money(cost) + ".");
			return;
		}
		if (!Economy.take(id, cost)) {
			reply(player, false, "Not enough Minecash.");
			return;
		}

		String stack = ShopDefaults.itemWithEnchants(e.itemId(), e.enchants());
		String command = "give " + player.getUuidAsString() + " " + stack + " " + qty;
		if (!runCommand(server, command)) {
			Economy.add(id, cost); // refund
			sendBalance(player);
			reply(player, false, "Could not give that item. You were not charged.");
			return;
		}

		sendBalance(player);
		reply(player, true, "Bought " + qty + "x " + nameOf(e, item) + " for " + Fmt.money(cost) + ".");
	}

	private static void sell(ServerPlayerEntity player, Payloads.Action action) {
		Payloads.Entry e = Economy.findEntry(action.key());
		if (e == null || e.sell() < 0 || Economy.isEnchanted(e)) {
			reply(player, false, "That item can't be sold.");
			return;
		}
		Item item = itemOf(e.itemId());
		if (item == null) {
			reply(player, false, "That item no longer exists.");
			return;
		}

		PlayerInventory inv = player.getInventory();

		int owned = 0;
		for (int i = 0; i < MAIN_SLOTS; i++) {
			ItemStack s = inv.getStack(i);
			if (isSellable(s, item)) owned += s.getCount();
		}
		if (owned <= 0) {
			reply(player, false, "You don't have any to sell.");
			return;
		}

		int wanted = action.type() == Payloads.Action.SELL_ALL ? owned : Math.max(1, Math.min(owned, action.amount()));

		int left = wanted;
		for (int i = 0; i < MAIN_SLOTS && left > 0; i++) {
			ItemStack s = inv.getStack(i);
			if (!isSellable(s, item)) continue;
			int take = Math.min(left, s.getCount());
			s.decrement(take);
			left -= take;
			if (s.isEmpty()) inv.setStack(i, ItemStack.EMPTY);
		}

		long earned = e.sell() * wanted;
		Economy.add(player.getUuid(), earned);
		sendBalance(player);
		reply(player, true, "Sold " + wanted + "x " + nameOf(e, item) + " for " + Fmt.money(earned) + ".");
	}

	/** Enchanted items are never sold at the plain-item price. */
	static boolean isSellable(ItemStack stack, Item item) {
		return !stack.isEmpty() && stack.isOf(item) && !stack.hasEnchantments();
	}

	/** Runs a command as the (silent) server console. Returns true if it succeeded. */
	private static boolean runCommand(MinecraftServer server, String command) {
		try {
			CommandDispatcher<ServerCommandSource> dispatcher = server.getCommandManager().getDispatcher();
			int result = dispatcher.execute(command, server.getCommandSource().withSilent());
			return result > 0;
		} catch (Exception e) {
			Minecash.LOGGER.warn("Shop command failed: {}", command, e);
			return false;
		}
	}
}
