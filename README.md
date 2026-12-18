# UcucraftItems

Custom ores, rose-gold equipment, profession tools, and resource-pack generation for Paper. Requires Paper 26.4 and Java 25. Items also provides Enderstone ore definitions for WorldEvents and the blacksmith hammer used by Skills.

## Features

- **Rose Gold** — craft a *Raw Rose Gold Alloy* from raw iron + raw gold + raw
  copper (shapeless), then smelt it into a *Rose Gold Ingot*. Ingots craft a full
  rose gold armor set that sits between iron and diamond (higher armor, with
  toughness).
- **Lockpick** — a simple custom item with its own texture and recipe.
- **Season and weather items** — 22 items drawn with the mob art kit and dropped by
  mobs (UCUCraft Mobs) and weather events (UCUCraft Weather), which also give them
  their effects:
  - worn: Christmas Hat, Straw Hat, Fur Hood (drawn on the head by their item model),
    Fur Coat, Linen Shirt, Snowshoes, Hobnail Boots, Ice Skates (own armour layers);
  - held: Thermometer, Storm Glass, Weather Vane, Waterskin, Hand Warmer, Umbrella,
    Farmer's Almanac, Frost Cloth;
  - finds: Aurora Shard, Eclipse Shard, Fulgurite, Meteoric Iron, Pumice, Obsidian Glass.

  Names and lore are in `lang/<language>.yml` under `item-names` and `item-lore`. They
  ride on vanilla materials (a straw hat is a leather helmet, a thermometer a stick), so
  vanilla crafting recipes refuse every custom item; only this plugin's recipes take them.
- **Farm and kitchen** — seeds, harvests and dishes for UCUCraft Farming, which grows
  them, with every crop's four growth-stage models (`crop_<crop>_<stage>`) in the bundled pack:
  - seeds for rice, corn, tomato, chili, barley, flax and lettuce; cuttings, seedlings and
    runners for grapes, tea, coffee, cranberries and cloudberries;
  - harvests: corn, tomato, chili, lettuce, grapes and both berries are edible raw; rice,
    tea leaves, coffee beans, barley and flax are for cooking;
  - dishes: Rice Bowl, Chili Stew, Garden Salad, Roasted Corn (furnace), Hot Tea, Iced Tea
    and Coffee (Speed and Haste for 90 s). Bowls and bottles come back when eaten; barley
    crafts into bread and flax into a Linen Shirt.

  Food values are under each item's `food:` (nutrition, saturation, eat time, drink, the
  item left behind and effects), and UCUCraft Weather makes the hot and cold dishes warm or
  cool you.
- **Armor revamp** — armor values are rebalanced into an explicit progression and
  vanilla pieces are overwritten the moment they are worn:

  | Tier       | Helmet | Chest | Legs | Boots | Total | Full-set bonus |
  |------------|:------:|:-----:|:----:|:-----:|:-----:|----------------|
  | Leather    | 1 | 2 | 1 | 1 | **5**  | Speed |
  | Copper     | 2 | 3 | 2 | 1 | **8**  | — |
  | Chainmail  | 2 | 4 | 3 | 2 | **11** | — |
  | Iron       | 2 | 6 | 5 | 2 | **15** | — |
  | Rose Gold  | 3 | 6 | 5 | 3 | **17** (+toughness) | — |

  Vanilla **gold** armor keeps its normal armor values but grants a **Haste +
  Speed** full-set bonus. Diamond and netherite are left fully vanilla (no tier,
  no bonus). Chainmail is now craftable from iron ingots + nuggets.

## Building

Requires JDK 25. Uses the Paper `26.4.build.61-alpha` API.

```sh
gradle build          # or ./gradlew build
```

The jar lands in `build/libs/ucucraft-items-0.9.0.jar`. Drop it in `plugins/`.

> On Windows with a non-ASCII path, the `gradlew` launcher can fail to locate the
> wrapper jar — use the installed `gradle` instead.

## Commands

`/items` is admin only.

| Command | What it does |
|---|---|
| `/items help` | List the commands. Also shown with no arguments. |
| `/items give <item> [player] [amount]` | Give a custom item. |
| `/items pack` | Generate the resource pack (`plugins/UcucraftItems/UcucraftItems-Pack.zip`) and resend it to everyone online. |
| `/items reload` | Reload config, language, recipes and armor tiers. |

Custom item ids: `rose_gold_alloy`, `rose_gold_ingot`, `lockpick`,
`rose_gold_helmet`, `rose_gold_chestplate`, `rose_gold_leggings`,
`rose_gold_boots`.

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `ucucraft.items.admin` | op | Every `/items` command. |

## Messages

Chat replies use the `[Items]` prefix in rose gold. Items sends nothing to the action bar, boss bar or titles. It follows the [plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) with no exceptions.

## Configuration

- `config.yml` — item definitions, recipes, and armor tiers. Base
  materials, models, recipe shapes, armor values and set effects are all editable.
  After changing armor numbers, bump `armor.stamp-version` to re-stamp worn gear.
- `lang/en.yml`, `lang/uk.yml` — messages and the chat prefix (MiniMessage). Select one with
  `language:` in `config.yml`. New keys are added to an existing file on startup; edited
  values are kept.

## Resource pack

Put your own textures in `plugins/UcucraftItems/textures/` and run `/items pack`.

- On first run that folder is seeded with placeholder PNGs so you can see the exact
  paths and sizes to match:
  - `item/<id>.png` — 16×16 inventory icons (`rose_gold_ingot`, `rose_gold_alloy`,
    `lockpick`, `rose_gold_helmet`, `rose_gold_chestplate`, `rose_gold_leggings`,
    `rose_gold_boots`)
  - `entity/equipment/humanoid/rose_gold.png` and
    `entity/equipment/humanoid_leggings/rose_gold.png` — 64×32 worn-armor layers
- Replace those files with your artwork (keep the names/paths) and run `/items pack`
  again. The command rebuilds `UcucraftItems-Pack.zip` around your textures plus the
  generated item models and `pack.mcmeta`.

The plugin delivers the pack itself. At startup it builds the zip and serves it from a
built-in web server on TCP port 8101 (`resource-pack.host`). Each joining player is
offered the pack at the address they used to connect. `/items pack` re-sends a changed
pack to everyone online. Open the port to players in your firewall. Set
`resource-pack.host.public-address` when players join through a proxy, or turn
`resource-pack.host.enabled` off to host the zip elsewhere. To combine it with another
server pack, merge its `assets/` into that pack instead.

The custom-model namespace is set by `resource-pack.namespace` in `config.yml`.

The season and weather items come ready-made in the jar (`pack/files.txt` lists them): 3D item
models, textures and equipment layers exported by `art/items.py` in ucucraft-mobs. A drop-in file
at the same path in the generated pack folder wins. Hats use the `slot: head` setting: worn
without an armour layer, they are drawn by their item model, like a carved pumpkin.

## Blacksmith hammer

Five iron ingots and two sticks make a reusable hammer. Only a blacksmith can craft it. Skills supplies the class check and anvil interaction. See the [forge guide](../ucucraft-skills/docs/blacksmith.md).

## Enderstone ores

The Endstone Blight event places five mineral variants. Items uses a native ore block for mining and a custom model for its appearance. Fortune uses the native drop table. Silk Touch yields the matching placeable sample.

The five IDs are `enderstone_diamond_ore`, `enderstone_gold_ore`, `enderstone_iron_ore`, `enderstone_redstone_ore` and `enderstone_coal_ore`. Distribute the generated resource pack to players to show the custom textures. To change the art, edit `plugins/UcucraftItems/textures/block/enderstone_<mineral>_ore.png` and run `/items pack`.
