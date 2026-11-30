package com.minecash;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.UUID;

/**
 * /minecash balance [player]
 * /minecash pay <player> <amount>
 * /minecash add|remove|set <player> <amount>        (operators)
 * /minecash price set <item> <buy> <sell>            (operators, -1 = not available)
 * /minecash price reset <item>                       (operators)
 * /minecash price enchanted <name> <buy>             (operators)
 */
public final class MinecashCommands {
	private static final long PRICE_MAX = 1_000_000_000L;
	private static CommandDispatcher<ServerCommandSource> dispatcher;

	private MinecashCommands() {}

	/**
	 * "Is this source an operator?" without touching the permission API (which changed
	 * between versions): ask whether the source may run vanilla /give.
	 */
	private static boolean isAdmin(ServerCommandSource source) {
		if (dispatcher == null) return false;
		CommandNode<ServerCommandSource> give = dispatcher.getRoot().getChild("give");
		return give != null && give.canUse(source);
	}

	public static void register(CommandDispatcher<ServerCommandSource> d) {
		dispatcher = d;

		d.register(CommandManager.literal("minecash")
			.executes(MinecashCommands::balanceSelf)

			.then(CommandManager.literal("balance")
				.executes(MinecashCommands::balanceSelf)
				.then(CommandManager.argument("player", EntityArgumentType.player())
					.executes(MinecashCommands::balanceOther)))

			.then(CommandManager.literal("pay")
				.then(CommandManager.argument("player", EntityArgumentType.player())
					.then(CommandManager.argument("amount", LongArgumentType.longArg(1, Economy.MAX))
						.executes(MinecashCommands::pay))))

			.then(CommandManager.literal("add").requires(MinecashCommands::isAdmin)
				.then(CommandManager.argument("player", EntityArgumentType.player())
					.then(CommandManager.argument("amount", LongArgumentType.longArg(1, Economy.MAX))
						.executes(ctx -> modify(ctx, 0)))))

			.then(CommandManager.literal("remove").requires(MinecashCommands::isAdmin)
				.then(CommandManager.argument("player", EntityArgumentType.player())
					.then(CommandManager.argument("amount", LongArgumentType.longArg(1, Economy.MAX))
						.executes(ctx -> modify(ctx, 1)))))

			.then(CommandManager.literal("set").requires(MinecashCommands::isAdmin)
				.then(CommandManager.argument("player", EntityArgumentType.player())
					.then(CommandManager.argument("amount", LongArgumentType.longArg(0, Economy.MAX))
						.executes(ctx -> modify(ctx, 2)))))

			.then(CommandManager.literal("price").requires(MinecashCommands::isAdmin)
				.then(CommandManager.literal("set")
					.then(CommandManager.argument("item", IdentifierArgumentType.identifier())
						.then(CommandManager.argument("buy", LongArgumentType.longArg(-1, PRICE_MAX))
							.then(CommandManager.argument("sell", LongArgumentType.longArg(-1, PRICE_MAX))
								.executes(MinecashCommands::priceSet)))))
				.then(CommandManager.literal("reset")
					.then(CommandManager.argument("item", IdentifierArgumentType.identifier())
						.executes(MinecashCommands::priceReset)))
				.then(CommandManager.literal("enchanted")
					.then(CommandManager.argument("name", StringArgumentType.word())
						.then(CommandManager.argument("buy", LongArgumentType.longArg(-1, PRICE_MAX))
							.executes(MinecashCommands::priceEnchanted)))))
		);
	}

	// ---- balance / pay ----

	private static int balanceSelf(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
		ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
		Economy.use(ctx.getSource().getServer());
		long bal = Economy.getBalance(player.getUuid());
		ctx.getSource().sendFeedback(() -> Text.literal("§6[Minecash] §fYour balance: §e" + Fmt.money(bal)), false);
		return 1;
	}

	private static int balanceOther(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
		ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
		Economy.use(ctx.getSource().getServer());
		long bal = Economy.getBalance(target.getUuid());
		String name = target.getName().getString();
		ctx.getSource().sendFeedback(() -> Text.literal("§6[Minecash] §f" + name + " has §e" + Fmt.money(bal)), false);
		return 1;
	}

	private static int pay(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
		ServerPlayerEntity from = ctx.getSource().getPlayerOrThrow();
		ServerPlayerEntity to = EntityArgumentType.getPlayer(ctx, "player");
		long amount = LongArgumentType.getLong(ctx, "amount");
		MinecraftServer server = ctx.getSource().getServer();
		Economy.use(server);

		if (from.getUuid().equals(to.getUuid())) {
			ctx.getSource().sendError(Text.literal("You can't pay yourself."));
			return 0;
		}
		if (!Economy.take(from.getUuid(), amount)) {
			ctx.getSource().sendError(Text.literal("You don't have " + Fmt.money(amount) + "."));
			return 0;
		}
		Economy.add(to.getUuid(), amount);
		ShopServer.sendBalance(from);
		ShopServer.sendBalance(to);

		String fromName = from.getName().getString();
		String toName = to.getName().getString();
		ctx.getSource().sendFeedback(() -> Text.literal("§6[Minecash] §fYou paid §e" + Fmt.money(amount) + " §fto " + toName + "."), false);
		to.sendMessage(Text.literal("§6[Minecash] §f" + fromName + " paid you §e" + Fmt.money(amount) + "§f."), false);
		return 1;
	}

	// ---- admin: balances ----

	/** mode: 0 = add, 1 = remove, 2 = set. */
	private static int modify(CommandContext<ServerCommandSource> ctx, int mode) throws CommandSyntaxException {
		ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
		long amount = LongArgumentType.getLong(ctx, "amount");
		Economy.use(ctx.getSource().getServer());

		UUID id = target.getUuid();
		long result = switch (mode) {
			case 0 -> Economy.add(id, amount);
			case 1 -> Economy.add(id, -amount);
			default -> Economy.set(id, amount);
		};
		ShopServer.sendBalance(target);

		String name = target.getName().getString();
		String verb = switch (mode) {
			case 0 -> "Added " + Fmt.money(amount) + " to ";
			case 1 -> "Removed " + Fmt.money(amount) + " from ";
			default -> "Set balance to " + Fmt.money(amount) + " for ";
		};
		ctx.getSource().sendFeedback(() -> Text.literal("§6[Minecash] §f" + verb + name + ". New balance: §e" + Fmt.money(result)), true);
		target.sendMessage(Text.literal("§6[Minecash] §fYour balance is now §e" + Fmt.money(result) + "§f."), false);
		return 1;
	}

	// ---- admin: prices ----

	private static int priceSet(CommandContext<ServerCommandSource> ctx) {
		Identifier item = IdentifierArgumentType.getIdentifier(ctx, "item");
		long buy = LongArgumentType.getLong(ctx, "buy");
		long sell = LongArgumentType.getLong(ctx, "sell");
		MinecraftServer server = ctx.getSource().getServer();
		Economy.use(server);

		if (!Registries.ITEM.containsId(item)) {
			ctx.getSource().sendError(Text.literal("Unknown item: " + item));
			return 0;
		}
		Economy.setPrice(item.toString(), buy, sell);
		ShopServer.sendCatalogToEveryone(server);

		String buyText = buy < 0 ? "not for sale" : Fmt.money(buy);
		String sellText = sell < 0 ? "can't be sold" : Fmt.money(sell);
		ctx.getSource().sendFeedback(() -> Text.literal("§6[Minecash] §f" + item + ": buy " + buyText + ", sell " + sellText + "."), true);
		return 1;
	}

	private static int priceReset(CommandContext<ServerCommandSource> ctx) {
		Identifier item = IdentifierArgumentType.getIdentifier(ctx, "item");
		MinecraftServer server = ctx.getSource().getServer();
		Economy.use(server);
		Economy.resetPrice(item.toString());
		ShopServer.sendCatalogToEveryone(server);
		ctx.getSource().sendFeedback(() -> Text.literal("§6[Minecash] §fReset the price of " + item + " to its default."), true);
		return 1;
	}

	private static int priceEnchanted(CommandContext<ServerCommandSource> ctx) {
		String name = StringArgumentType.getString(ctx, "name");
		long buy = LongArgumentType.getLong(ctx, "buy");
		MinecraftServer server = ctx.getSource().getServer();
		Economy.use(server);

		boolean known = false;
		StringBuilder names = new StringBuilder();
		for (ShopDefaults.Ench en : ShopDefaults.ENCHANTED) {
			if (en.key().equals(name)) known = true;
			if (names.length() > 0) names.append(", ");
			names.append(en.key());
		}
		if (!known) {
			ctx.getSource().sendError(Text.literal("Unknown enchanted item. Options: " + names));
			return 0;
		}
		Economy.setEnchantedPrice(name, buy);
		ShopServer.sendCatalogToEveryone(server);
		String priceText = buy < 0 ? "not for sale" : Fmt.money(buy);
		ctx.getSource().sendFeedback(() -> Text.literal("§6[Minecash] §fEnchanted " + name + ": " + priceText + "."), true);
		return 1;
	}
}
