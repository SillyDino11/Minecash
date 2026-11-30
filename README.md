# Minecash (Fabric, Minecraft 1.21.11)

A shop economy for Minecraft. Sell items for **Minecash**, buy items (including
enchanted gear) with it, and keep your balance on a HUD counter you can restyle.

Press **J** to open the shop (changeable in the menu's **Settings** tab).

## Features

- **Shop menu** with Buy, Sell, Enchanted, HUD and Settings tabs
- **Sell** items from your inventory (1 or all of a kind) for Minecash
- **Buy** items with Minecash (1 or a stack of 16), filtered by category
- **Enchanted shop**: ready-made gear like the Ultimate Sword, Ultimate Pickaxe,
  full armor, Elytra and Mending books
- **HUD counter** showing your balance, with a live-preview settings tab
- **Commands** for checking, paying and managing money, and for setting prices in game
- Balances and price changes are saved with the world

Enchanted items are never sold at the plain-item price, and worn armor and
the offhand are never sold.

## HUD customization (HUD tab)

Counter on/off, corner (top/bottom, left/right), color, full number or compact
(1.2K), background, "Minecash:" label, coin icon, and X/Y offset. Settings are
saved to `config/minecash.json`.

## Settings tab

Change the menu key (cycle through J, K, M, B, ... or use Options > Controls), turn
sound effects on/off, and pick which tab the menu opens on.

## Commands

| Command | Who | What |
|---|---|---|
| `/minecash` or `/minecash balance` | everyone | Show your balance |
| `/minecash balance <player>` | everyone | Show another player's balance |
| `/minecash pay <player> <amount>` | everyone | Send Minecash to someone |
| `/minecash add <player> <amount>` | operators | Give Minecash |
| `/minecash remove <player> <amount>` | operators | Take Minecash |
| `/minecash set <player> <amount>` | operators | Set a balance |
| `/minecash price set <item> <buy> <sell>` | operators | Set prices (`-1` = not available) |
| `/minecash price reset <item>` | operators | Back to the default price |
| `/minecash price enchanted <name> <buy>` | operators | Set an enchanted item's price |

Operator commands work for anyone who can run vanilla `/give`. In singleplayer
or when hosting (e4all, LAN), turn on **Allow Cheats**.

Enchanted names: `sword`, `pickaxe`, `axe`, `helmet`, `chestplate`, `leggings`,
`boots`, `bow`, `rod`, `netherite_sword`, `netherite_pickaxe`, `elytra`,
`book_mending`, `book_fortune`, `book_looting`.

Example: `/minecash add Steve 500`, `/minecash price set minecraft:diamond 100 50`

## Requirements

- Minecraft Java 1.21.11, Fabric Loader 0.18+, Fabric API
- Minecash must be installed **on the server and on every player's client**
  (the server holds the money, the client shows the menu and HUD)
- Works in singleplayer and when hosting with e4all / LAN

## Download

Grab the latest jar from the [Releases](../../releases) page and put it in your
`mods` folder along with Fabric API.

## Build

1. Install JDK 21.
2. Run `gradle wrapper` once, then `./gradlew build`.
3. The jar is in `build/libs/minecash-1.0.0.jar`.

No computer set up? Pushing to GitHub runs the included workflow
(`.github/workflows/build.yml`) and builds the jar in the **Actions** tab.

## Customising

- Default prices and the enchanted item list: `ShopDefaults.java`
- Shop rules (buying, selling): `ShopServer.java`
- Commands: `MinecashCommands.java`
- Menu layout: `client/MinecashScreen.java`
- HUD look: `client/Hud.java`, `client/HudConfig.java`
- Default key: `client/MinecashClient.java` (also rebindable in Controls)

Not affiliated with Mojang or Microsoft.
