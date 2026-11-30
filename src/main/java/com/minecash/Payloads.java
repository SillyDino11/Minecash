package com.minecash;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Network packets between the server (economy) and the client (menu + HUD). */
public final class Payloads {
	private Payloads() {}

	/** Server -> client: the player's current balance. */
	public record Balance(long amount) implements CustomPayload {
		public static final CustomPayload.Id<Balance> ID = new CustomPayload.Id<>(Identifier.of(Minecash.MOD_ID, "balance"));
		public static final PacketCodec<RegistryByteBuf, Balance> CODEC = new PacketCodec<RegistryByteBuf, Balance>() {
			@Override
			public Balance decode(RegistryByteBuf buf) {
				return new Balance(buf.readLong());
			}

			@Override
			public void encode(RegistryByteBuf buf, Balance value) {
				buf.writeLong(value.amount());
			}
		};

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** One shop listing. buy/sell of -1 means "not available". */
	public record Entry(String key, String itemId, String title, String category, String enchants, long buy, long sell) {}

	/** Server -> client: everything that can be bought or sold. */
	public record Catalog(List<Entry> entries) implements CustomPayload {
		public static final CustomPayload.Id<Catalog> ID = new CustomPayload.Id<>(Identifier.of(Minecash.MOD_ID, "catalog"));
		public static final PacketCodec<RegistryByteBuf, Catalog> CODEC = new PacketCodec<RegistryByteBuf, Catalog>() {
			@Override
			public Catalog decode(RegistryByteBuf buf) {
				int n = buf.readVarInt();
				List<Entry> list = new ArrayList<>(n);
				for (int i = 0; i < n; i++) {
					String key = buf.readString();
					String itemId = buf.readString();
					String title = buf.readString();
					String category = buf.readString();
					String enchants = buf.readString();
					long buy = buf.readLong();
					long sell = buf.readLong();
					list.add(new Entry(key, itemId, title, category, enchants, buy, sell));
				}
				return new Catalog(list);
			}

			@Override
			public void encode(RegistryByteBuf buf, Catalog value) {
				buf.writeVarInt(value.entries().size());
				for (Entry e : value.entries()) {
					buf.writeString(e.key());
					buf.writeString(e.itemId());
					buf.writeString(e.title());
					buf.writeString(e.category());
					buf.writeString(e.enchants());
					buf.writeLong(e.buy());
					buf.writeLong(e.sell());
				}
			}
		};

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** Server -> client: result of the last action, shown in the menu. */
	public record Result(boolean ok, String message) implements CustomPayload {
		public static final CustomPayload.Id<Result> ID = new CustomPayload.Id<>(Identifier.of(Minecash.MOD_ID, "result"));
		public static final PacketCodec<RegistryByteBuf, Result> CODEC = new PacketCodec<RegistryByteBuf, Result>() {
			@Override
			public Result decode(RegistryByteBuf buf) {
				boolean ok = buf.readBoolean();
				String message = buf.readString();
				return new Result(ok, message);
			}

			@Override
			public void encode(RegistryByteBuf buf, Result value) {
				buf.writeBoolean(value.ok());
				buf.writeString(value.message());
			}
		};

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** Client -> server: refresh / buy / sell. */
	public record Action(int type, String key, int amount) implements CustomPayload {
		public static final int REFRESH = 0;
		public static final int BUY = 1;
		public static final int SELL = 2;
		public static final int SELL_ALL = 3;

		public static final CustomPayload.Id<Action> ID = new CustomPayload.Id<>(Identifier.of(Minecash.MOD_ID, "action"));
		public static final PacketCodec<RegistryByteBuf, Action> CODEC = new PacketCodec<RegistryByteBuf, Action>() {
			@Override
			public Action decode(RegistryByteBuf buf) {
				int type = buf.readVarInt();
				String key = buf.readString();
				int amount = buf.readVarInt();
				return new Action(type, key, amount);
			}

			@Override
			public void encode(RegistryByteBuf buf, Action value) {
				buf.writeVarInt(value.type());
				buf.writeString(value.key());
				buf.writeVarInt(value.amount());
			}
		};

		@Override
		public CustomPayload.Id<? extends CustomPayload> getId() {
			return ID;
		}
	}
}
