package com.minecash.client;

import com.minecash.Economy;
import com.minecash.Fmt;
import com.minecash.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MinecashScreen extends Screen {
	private static final int PANEL_W = 400;
	private static final int PANEL_H = 228;
	private static final int ROWS = 6;
	private static final int ROW_H = 24;

	private static final int TAB_BUY = 0;
	private static final int TAB_SELL = 1;
	private static final int TAB_ENCHANTED = 2;
	private static final int TAB_HUD = 3;
	private static final int TAB_SETTINGS = 4;

	/** Keys the Settings tab cycles through for the menu key. */
	private static final int[] KEY_CHOICES = {
		GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_M, GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_G,
		GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_N, GLFW.GLFW_KEY_O, GLFW.GLFW_KEY_P, GLFW.GLFW_KEY_U,
		GLFW.GLFW_KEY_Y, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_Z,
		GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_F6, GLFW.GLFW_KEY_F7, GLFW.GLFW_KEY_F8
	};
	private static final String[] START_NAMES = {"Buy", "Sell", "Enchanted"};

	private static final int BG_DIM = 0xB0000000;
	private static final int PANEL_BG = 0xF0141821;
	private static final int PANEL_BORDER = 0xFF2A3142;
	private static final int ROW_A = 0xFF1B202B;
	private static final int ROW_B = 0xFF171B24;
	private static final int TEXT_MAIN = 0xFFFFFFFF;
	private static final int TEXT_MUTED = 0xFF8A93A6;
	private static final int GOLD = 0xFFFFD84A;
	private static final int GREEN = 0xFF5EE08A;
	private static final int RED = 0xFFFF6B6B;
	private static final int PURPLE = 0xFFB26BFF;

	private record Row(Payloads.Entry entry, ItemStack stack, String name, int owned) {}

	private final Map<String, ItemStack> stackCache = new HashMap<>();

	private int tab = HudConfig.get().startTab;
	private int page;
	private int categoryIndex;
	private final List<String> categories = new ArrayList<>();
	private List<Row> rows = List.of();
	private boolean requested;

	private final ButtonWidget[] tabBtns = new ButtonWidget[5];
	private final ButtonWidget[] btnA = new ButtonWidget[ROWS];
	private final ButtonWidget[] btnB = new ButtonWidget[ROWS];
	private ButtonWidget prevBtn;
	private ButtonWidget nextBtn;
	private ButtonWidget categoryBtn;

	private ButtonWidget hudShow;
	private ButtonWidget hudPos;
	private ButtonWidget hudColor;
	private ButtonWidget hudStyle;
	private ButtonWidget hudBg;
	private ButtonWidget hudLabel;
	private ButtonWidget hudIcon;
	private ButtonWidget hudReset;
	private ButtonWidget offXMinus;
	private ButtonWidget offXPlus;
	private ButtonWidget offYMinus;
	private ButtonWidget offYPlus;

	private ButtonWidget keyPrev;
	private ButtonWidget keyBtn;
	private ButtonWidget keyNext;
	private ButtonWidget keyReset;
	private ButtonWidget soundBtn;
	private ButtonWidget startBtn;

	public MinecashScreen() {
		super(Text.literal("Minecash"));
	}

	private ButtonWidget add(int x, int y, int w, int h, String label, ButtonWidget.PressAction action) {
		return addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, h).build());
	}

	@Override
	protected void init() {
		int x = (width - PANEL_W) / 2;
		int y = (height - PANEL_H) / 2;

		// tabs
		String[] tabNames = {"Buy", "Sell", "Enchanted", "HUD", "Settings"};
		int[] tabWidths = {40, 40, 64, 38, 58};
		int tx = x + 12;
		for (int i = 0; i < 5; i++) {
			final int index = i;
			tabBtns[i] = add(tx, y + 8, tabWidths[i], 16, tabNames[i], b -> setTab(index));
			tx += tabWidths[i] + 4;
		}

		// item rows: two buttons per row
		int listTop = y + 30;
		int right = x + PANEL_W - 16;
		for (int i = 0; i < ROWS; i++) {
			final int slot = i;
			int ry = listTop + i * ROW_H + 2;
			btnB[i] = add(right - 56, ry, 56, 20, "", b -> pressB(slot));
			btnA[i] = add(right - 56 - 4 - 52, ry, 52, 20, "", b -> pressA(slot));
		}

		// page controls
		int controlsY = y + 180;
		prevBtn = add(x + 12, controlsY, 22, 18, "<", b -> page(-1));
		nextBtn = add(x + 38, controlsY, 22, 18, ">", b -> page(1));
		categoryBtn = add(x + PANEL_W - 12 - 150, controlsY, 150, 18, "", b -> {
			categoryIndex++;
			page = 0;
		});

		// HUD settings
		int colW = 164;
		int leftX = x + 12;
		int rightX = x + PANEL_W - 12 - colW;
		HudConfig c = HudConfig.get();

		hudShow = add(leftX, y + 34, colW, 20, "", b -> {
			c.enabled = !c.enabled;
			c.save();
		});
		hudPos = add(leftX, y + 58, colW, 20, "", b -> {
			c.corner = (c.corner + 1) % HudConfig.CORNER_NAMES.length;
			c.save();
		});
		hudColor = add(leftX, y + 82, colW, 20, "", b -> {
			c.colorIndex = (c.colorIndex + 1) % HudConfig.COLORS.length;
			c.save();
		});
		hudStyle = add(leftX, y + 106, colW, 20, "", b -> {
			c.style = c.style == 0 ? 1 : 0;
			c.save();
		});
		hudBg = add(rightX, y + 34, colW, 20, "", b -> {
			c.background = !c.background;
			c.save();
		});
		hudLabel = add(rightX, y + 58, colW, 20, "", b -> {
			c.label = !c.label;
			c.save();
		});
		hudIcon = add(rightX, y + 82, colW, 20, "", b -> {
			c.icon = !c.icon;
			c.save();
		});
		hudReset = add(rightX, y + 106, colW, 20, "Reset to defaults", b -> {
			c.resetToDefaults();
			c.save();
		});

		int offW = (PANEL_W - 24 - 3 * 4) / 4;
		int offY = y + 134;
		offXMinus = add(x + 12, offY, offW, 18, "X  -5", b -> {
			c.offsetX = Math.max(0, c.offsetX - 5);
			c.save();
		});
		offXPlus = add(x + 12 + (offW + 4), offY, offW, 18, "X  +5", b -> {
			c.offsetX = Math.min(600, c.offsetX + 5);
			c.save();
		});
		offYMinus = add(x + 12 + 2 * (offW + 4), offY, offW, 18, "Y  -5", b -> {
			c.offsetY = Math.max(0, c.offsetY - 5);
			c.save();
		});
		offYPlus = add(x + 12 + 3 * (offW + 4), offY, offW, 18, "Y  +5", b -> {
			c.offsetY = Math.min(600, c.offsetY + 5);
			c.save();
		});

		// Settings
		int sx = x + 12;
		int sw = PANEL_W - 24;
		keyPrev = add(sx, y + 52, 22, 20, "<", b -> cycleKey(-1));
		keyBtn = add(sx + 26, y + 52, sw - 52, 20, "", b -> cycleKey(1));
		keyNext = add(sx + sw - 22, y + 52, 22, 20, ">", b -> cycleKey(1));
		keyReset = add(sx, y + 76, sw, 20, "Reset menu key to J", b -> setKey(GLFW.GLFW_KEY_J));
		soundBtn = add(sx, y + 142, sw, 20, "", b -> {
			c.sounds = !c.sounds;
			c.save();
		});
		startBtn = add(sx, y + 166, sw, 20, "", b -> {
			c.startTab = (c.startTab + 1) % 3;
			c.save();
		});

		if (!requested) {
			requested = true;
			try {
				ClientPlayNetworking.send(new Payloads.Action(Payloads.Action.REFRESH, "", 0));
			} catch (Exception e) {
				ClientState.setStatus(false, "Minecash isn't installed on this server.");
			}
		}
		updateWidgets();
	}

	// ---- key binding ----

	private int currentKeyIndex() {
		KeyBinding kb = MinecashClient.openMenuKey();
		if (kb == null) return -1;
		String bound = kb.getBoundKeyTranslationKey();
		for (int i = 0; i < KEY_CHOICES.length; i++) {
			if (InputUtil.Type.KEYSYM.createFromCode(KEY_CHOICES[i]).getTranslationKey().equals(bound)) return i;
		}
		return -1;
	}

	private void cycleKey(int dir) {
		int i = currentKeyIndex();
		int next = i < 0 ? 0 : Math.floorMod(i + dir, KEY_CHOICES.length);
		setKey(KEY_CHOICES[next]);
	}

	private void setKey(int code) {
		KeyBinding kb = MinecashClient.openMenuKey();
		if (kb == null) return;
		kb.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(code));
		KeyBinding.updateKeysByCode();
		MinecraftClient.getInstance().options.write();
	}

	// ---- actions ----

	private void setTab(int newTab) {
		tab = newTab;
		page = 0;
		updateWidgets();
	}

	private void page(int delta) {
		page += delta;
		updateWidgets();
	}

	private void send(int type, String key, int amount) {
		try {
			ClientPlayNetworking.send(new Payloads.Action(type, key, amount));
		} catch (Exception e) {
			ClientState.setStatus(false, "Couldn't reach the shop. Is Minecash installed on the server?");
		}
	}

	private Row rowAt(int slot) {
		int index = page * ROWS + slot;
		return (tab <= TAB_ENCHANTED && index < rows.size()) ? rows.get(index) : null;
	}

	private void pressA(int slot) {
		Row r = rowAt(slot);
		if (r == null) return;
		if (tab == TAB_SELL) {
			send(Payloads.Action.SELL, r.entry().key(), 1);
		} else {
			send(Payloads.Action.BUY, r.entry().key(), 1);
		}
	}

	private void pressB(int slot) {
		Row r = rowAt(slot);
		if (r == null) return;
		if (tab == TAB_SELL) {
			send(Payloads.Action.SELL_ALL, r.entry().key(), 0);
		} else if (tab == TAB_BUY) {
			send(Payloads.Action.BUY, r.entry().key(), 16);
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	// ---- data ----

	private ItemStack stackFor(String itemId) {
		return stackCache.computeIfAbsent(itemId, id -> {
			Identifier parsed = Identifier.tryParse(id);
			if (parsed == null || !Registries.ITEM.containsId(parsed)) return ItemStack.EMPTY;
			return new ItemStack(Registries.ITEM.get(parsed));
		});
	}

	private Map<String, Integer> inventoryCounts() {
		Map<String, Integer> counts = new HashMap<>();
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return counts;
		PlayerInventory inv = mc.player.getInventory();
		for (int i = 0; i < 36; i++) {
			ItemStack s = inv.getStack(i);
			if (s.isEmpty() || s.hasEnchantments()) continue;
			String id = Registries.ITEM.getId(s.getItem()).toString();
			counts.merge(id, s.getCount(), Integer::sum);
		}
		return counts;
	}

	private void rebuildRows() {
		List<Payloads.Entry> catalog = ClientState.catalog;

		// categories for the Buy tab filter
		List<String> found = new ArrayList<>();
		for (Payloads.Entry e : catalog) {
			if (e.buy() >= 0 && !Economy.ENCHANTED.equals(e.category()) && !found.contains(e.category())) {
				found.add(e.category());
			}
		}
		categories.clear();
		categories.add("All");
		categories.addAll(found);
		if (categoryIndex >= categories.size()) categoryIndex = 0;
		String filter = categories.get(categoryIndex);

		List<Row> out = new ArrayList<>();
		if (tab == TAB_BUY) {
			for (Payloads.Entry e : catalog) {
				if (e.buy() < 0 || Economy.ENCHANTED.equals(e.category())) continue;
				if (categoryIndex != 0 && !e.category().equals(filter)) continue;
				out.add(makeRow(e, 0));
			}
		} else if (tab == TAB_ENCHANTED) {
			for (Payloads.Entry e : catalog) {
				if (e.buy() < 0 || !Economy.ENCHANTED.equals(e.category())) continue;
				out.add(makeRow(e, 0));
			}
		} else if (tab == TAB_SELL) {
			Map<String, Integer> owned = inventoryCounts();
			for (Payloads.Entry e : catalog) {
				if (e.sell() < 0 || Economy.ENCHANTED.equals(e.category())) continue;
				int n = owned.getOrDefault(e.itemId(), 0);
				if (n > 0) out.add(makeRow(e, n));
			}
		}
		rows = out;

		int pages = Math.max(1, (rows.size() + ROWS - 1) / ROWS);
		if (page >= pages) page = pages - 1;
		if (page < 0) page = 0;
	}

	private Row makeRow(Payloads.Entry e, int owned) {
		ItemStack stack = stackFor(e.itemId());
		String name = !e.title().isEmpty() ? e.title()
			: (stack.isEmpty() ? Fmt.niceName(e.itemId()) : stack.getName().getString());
		return new Row(e, stack, name, owned);
	}

	// ---- widget state ----

	private void updateWidgets() {
		if (prevBtn == null || offYPlus == null || startBtn == null) return;
		rebuildRows();

		int x = (width - PANEL_W) / 2;
		int right = x + PANEL_W - 16;
		boolean listTab = tab <= TAB_ENCHANTED;
		int pages = Math.max(1, (rows.size() + ROWS - 1) / ROWS);
		long balance = Math.max(0, ClientState.balance);

		for (int i = 0; i < 5; i++) tabBtns[i].active = tab != i;

		for (int i = 0; i < ROWS; i++) {
			Row r = rowAt(i);
			boolean show = listTab && r != null;
			btnA[i].visible = show;
			btnB[i].visible = show && tab != TAB_ENCHANTED;
			if (!show) continue;

			if (tab == TAB_SELL) {
				btnA[i].setWidth(52);
				btnA[i].setX(right - 56 - 4 - 52);
				btnA[i].setMessage(Text.literal("Sell 1"));
				btnA[i].active = true;
				btnB[i].setMessage(Text.literal("All (" + r.owned() + ")"));
				btnB[i].active = true;
			} else if (tab == TAB_BUY) {
				btnA[i].setWidth(52);
				btnA[i].setX(right - 56 - 4 - 52);
				btnA[i].setMessage(Text.literal("Buy"));
				btnA[i].active = balance >= r.entry().buy();
				btnB[i].setMessage(Text.literal("x16"));
				btnB[i].active = balance >= r.entry().buy() * 16;
			} else {
				btnA[i].setWidth(112);
				btnA[i].setX(right - 112);
				btnA[i].setMessage(Text.literal("Buy  " + Fmt.money(r.entry().buy())));
				btnA[i].active = balance >= r.entry().buy();
			}
		}

		prevBtn.visible = listTab;
		nextBtn.visible = listTab;
		prevBtn.active = page > 0;
		nextBtn.active = page < pages - 1;
		categoryBtn.visible = tab == TAB_BUY;
		categoryBtn.setMessage(Text.literal("Category: " + categories.get(categoryIndex)));

		HudConfig c = HudConfig.get();
		boolean hud = tab == TAB_HUD;
		for (ButtonWidget b : new ButtonWidget[] {hudShow, hudPos, hudColor, hudStyle, hudBg, hudLabel, hudIcon,
			hudReset, offXMinus, offXPlus, offYMinus, offYPlus}) {
			b.visible = hud;
		}
		hudShow.setMessage(Text.literal("Counter: " + (c.enabled ? "ON" : "OFF")));
		hudPos.setMessage(Text.literal("Position: " + HudConfig.CORNER_NAMES[c.corner]));
		hudColor.setMessage(Text.literal("Color: " + HudConfig.COLOR_NAMES[c.colorIndex]));
		hudStyle.setMessage(Text.literal("Number: " + (c.style == 0 ? "Full (1,234)" : "Compact (1.2K)")));
		hudBg.setMessage(Text.literal("Background: " + (c.background ? "ON" : "OFF")));
		hudLabel.setMessage(Text.literal("Label: " + (c.label ? "ON" : "OFF")));
		hudIcon.setMessage(Text.literal("Coin icon: " + (c.icon ? "ON" : "OFF")));

		boolean settings = tab == TAB_SETTINGS;
		for (ButtonWidget b : new ButtonWidget[] {keyPrev, keyBtn, keyNext, keyReset, soundBtn, startBtn}) {
			b.visible = settings;
		}
		KeyBinding kb = MinecashClient.openMenuKey();
		String keyName = kb == null ? "?" : kb.getBoundKeyLocalizedText().getString();
		keyBtn.setMessage(Text.literal("Menu key: " + keyName));
		soundBtn.setMessage(Text.literal("Sound effects: " + (c.sounds ? "ON" : "OFF")));
		startBtn.setMessage(Text.literal("Open menu on tab: " + START_NAMES[Math.floorMod(c.startTab, 3)]));
	}

	// ---- rendering ----

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		updateWidgets();

		int x = (width - PANEL_W) / 2;
		int y = (height - PANEL_H) / 2;

		// the HUD tab leaves the world undimmed so you can see where the counter sits
		if (tab != TAB_HUD) ctx.fill(0, 0, width, height, BG_DIM);

		ctx.fill(x - 1, y - 1, x + PANEL_W + 1, y + PANEL_H + 1, PANEL_BORDER);
		ctx.fill(x, y, x + PANEL_W, y + PANEL_H, tab == TAB_HUD ? 0xE0141821 : PANEL_BG);
		ctx.fill(x, y, x + PANEL_W, y + 3, tab == TAB_ENCHANTED ? PURPLE : GOLD);

		// balance (top right)
		String bal = ClientState.balance < 0 ? "Balance: ..." : "Balance: " + Fmt.money(ClientState.balance);
		if (textRenderer.getWidth(bal) > 110) bal = "Balance: " + Fmt.compact(ClientState.balance);
		ctx.drawTextWithShadow(textRenderer, Text.literal(bal), x + PANEL_W - 12 - textRenderer.getWidth(bal), y + 12, GOLD);

		if (tab == TAB_HUD) {
			drawHudTab(ctx, x, y);
		} else if (tab == TAB_SETTINGS) {
			drawSettingsTab(ctx, x, y);
		} else {
			drawList(ctx, x, y);
		}

		super.render(ctx, mouseX, mouseY, delta);
	}

	private void drawList(DrawContext ctx, int x, int y) {
		int listTop = y + 30;
		int textLeft = x + 40;
		long balance = Math.max(0, ClientState.balance);

		if (rows.isEmpty()) {
			String msg;
			if (ClientState.catalog.isEmpty()) {
				msg = "Waiting for the server... (Minecash must be on the server too)";
			} else if (tab == TAB_SELL) {
				msg = "Nothing in your inventory can be sold.";
			} else {
				msg = "Nothing here.";
			}
			ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(msg), width / 2, listTop + 60, TEXT_MUTED);
		}

		for (int i = 0; i < ROWS; i++) {
			Row r = rowAt(i);
			int ry = listTop + i * ROW_H;
			ctx.fill(x + 12, ry, x + PANEL_W - 12, ry + ROW_H - 2, i % 2 == 0 ? ROW_A : ROW_B);
			if (r == null) continue;

			if (!r.stack().isEmpty()) ctx.drawItem(r.stack(), x + 18, ry + 3);

			boolean enchanted = tab == TAB_ENCHANTED;
			int buttonsWidth = tab == TAB_ENCHANTED ? 116 : 116;
			int maxText = x + PANEL_W - 16 - buttonsWidth - textLeft;

			ctx.drawTextWithShadow(textRenderer, Text.literal(trim(r.name(), maxText)), textLeft, ry + 3,
				enchanted ? PURPLE : TEXT_MAIN);

			String sub;
			int subColor = TEXT_MUTED;
			if (tab == TAB_SELL) {
				sub = Fmt.money(r.entry().sell()) + " each  ·  you have " + r.owned();
				subColor = GREEN;
			} else if (tab == TAB_BUY) {
				sub = Fmt.money(r.entry().buy()) + " each";
				if (balance < r.entry().buy()) subColor = RED;
			} else {
				sub = Fmt.enchantList(r.entry().enchants());
			}
			ctx.drawTextWithShadow(textRenderer, Text.literal(trim(sub, maxText)), textLeft, ry + 13, subColor);
		}

		// page text
		int pages = Math.max(1, (rows.size() + ROWS - 1) / ROWS);
		ctx.drawTextWithShadow(textRenderer, Text.literal("Page " + (page + 1) + " / " + pages),
			x + 68, y + 185, TEXT_MUTED);

		// status line
		long age = System.currentTimeMillis() - ClientState.statusAt;
		if (!ClientState.statusText.isEmpty() && age < 5000) {
			ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(trim(ClientState.statusText, PANEL_W - 24)),
				width / 2, y + PANEL_H - 20, ClientState.statusOk ? GREEN : RED);
		} else {
			String hint = tab == TAB_SELL ? "Click Sell to turn items into Minecash."
				: "Buy items with Minecash. Earn it by selling.";
			ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(hint), width / 2, y + PANEL_H - 20, TEXT_MUTED);
		}
	}

	private void drawSettingsTab(DrawContext ctx, int x, int y) {
		ctx.drawTextWithShadow(textRenderer, Text.literal("Keybinds"), x + 12, y + 38, GOLD);
		ctx.drawTextWithShadow(textRenderer, Text.literal("Click the key (or < >) to change the menu key."),
			x + 12, y + 100, TEXT_MUTED);
		ctx.drawTextWithShadow(textRenderer, Text.literal("Any key also works in Options > Controls > Key Binds."),
			x + 12, y + 111, 0xFF6B7488);
		ctx.drawTextWithShadow(textRenderer, Text.literal("Preferences"), x + 12, y + 128, GOLD);
	}

	private void drawHudTab(DrawContext ctx, int x, int y) {
		HudConfig c = HudConfig.get();

		ctx.drawTextWithShadow(textRenderer, Text.literal("Customize your balance counter"), x + 12, y + 14, TEXT_MUTED);

		String offsets = "Offset from corner:  X " + c.offsetX + "   Y " + c.offsetY;
		ctx.drawTextWithShadow(textRenderer, Text.literal(offsets), x + 12, y + 160, TEXT_MUTED);

		ctx.drawTextWithShadow(textRenderer, Text.literal("Preview:"), x + 12, y + 186, TEXT_MUTED);
		Hud.draw(ctx, textRenderer, c, ClientState.balance, x + 64, y + 180);

		if (!c.enabled) {
			ctx.drawTextWithShadow(textRenderer, Text.literal("(counter is hidden)"), x + 64 + 110, y + 186, RED);
		}
	}

	private String trim(String s, int maxWidth) {
		if (textRenderer.getWidth(s) <= maxWidth) return s;
		String ell = "...";
		int w = Math.max(0, maxWidth - textRenderer.getWidth(ell));
		return textRenderer.trimToWidth(s, w) + ell;
	}
}
