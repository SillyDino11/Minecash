package com.minecash.client;

import com.minecash.Fmt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

/** Draws the Minecash counter on the HUD (and as a preview inside the menu). */
public final class Hud {
	public static final int HEIGHT = 17;

	private Hud() {}

	public static String text(HudConfig c, long balance) {
		String amount = balance < 0 ? "..." : (c.style == 1 ? Fmt.compact(balance) : Fmt.plain(balance));
		return (c.label ? "Minecash: " : "") + "$" + amount;
	}

	public static int width(TextRenderer tr, HudConfig c, long balance) {
		return 8 + (c.icon ? 13 : 0) + tr.getWidth(text(c, balance));
	}

	/** Called every frame by the HUD registry. */
	public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
		HudConfig c = HudConfig.get();
		if (!c.enabled) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		TextRenderer tr = mc.textRenderer;
		int w = width(tr, c, ClientState.balance);
		int screenW = mc.getWindow().getScaledWidth();
		int screenH = mc.getWindow().getScaledHeight();

		boolean right = c.corner == 1 || c.corner == 3;
		boolean bottom = c.corner == 2 || c.corner == 3;
		int x = right ? screenW - w - c.offsetX : c.offsetX;
		int y = bottom ? screenH - HEIGHT - c.offsetY : c.offsetY;

		draw(ctx, tr, c, ClientState.balance, x, y);
	}

	public static void draw(DrawContext ctx, TextRenderer tr, HudConfig c, long balance, int x, int y) {
		int color = HudConfig.COLORS[c.colorIndex];
		int w = width(tr, c, balance);

		if (c.background) {
			ctx.fill(x, y, x + w, y + HEIGHT, 0x99000000);
			ctx.fill(x, y, x + 2, y + HEIGHT, color);
		}

		int tx = x + 4;
		if (c.icon) {
			coin(ctx, tx, y + 4);
			tx += 13;
		}
		ctx.drawTextWithShadow(tr, Text.literal(text(c, balance)), tx, y + 5, color);
	}

	/** A tiny 9x9 gold coin. */
	private static void coin(DrawContext ctx, int x, int y) {
		int gold = 0xFFFFC21A;
		int dark = 0xFFB07A00;
		int light = 0xFFFFE680;
		ctx.fill(x + 2, y, x + 7, y + 9, gold);
		ctx.fill(x, y + 2, x + 9, y + 7, gold);
		ctx.fill(x + 1, y + 1, x + 8, y + 8, gold);
		// outline
		ctx.fill(x + 2, y, x + 7, y + 1, dark);
		ctx.fill(x + 2, y + 8, x + 7, y + 9, dark);
		ctx.fill(x, y + 2, x + 1, y + 7, dark);
		ctx.fill(x + 8, y + 2, x + 9, y + 7, dark);
		ctx.fill(x + 1, y + 1, x + 2, y + 2, dark);
		ctx.fill(x + 7, y + 1, x + 8, y + 2, dark);
		ctx.fill(x + 1, y + 7, x + 2, y + 8, dark);
		ctx.fill(x + 7, y + 7, x + 8, y + 8, dark);
		// shine
		ctx.fill(x + 3, y + 2, x + 4, y + 5, light);
	}
}
