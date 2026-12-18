# UCUCraft Items agent guide

Start with `src/main/resources/config.yml` and `UcucraftItemsPlugin`. Items owns item IDs and visuals, Skills supplies Blacksmith access, Weather's world events place Enderstone deposits through the Items API, and Fishing builds fish, rods and bait through the `CustomItems` service and keys their behavior by ID. The mob drop materials (beeswax to serpent_scale) are for Mobs to drop by ID once its drop tables land (docs/DROPS.md there); their models come from `art/materials.py` in ucucraft-mobs (`python3 art/items.py <this repo>/src/main/resources/pack`). The original items (rose gold, hammer, lockpick, shimmer, Enderstone ores) are built on vanilla textures (tinted iron, the pickaxe handle, the bucket, end stone with vanilla ore veins) by `art/sprites.py` there, and the 32 fish sprites by `art/fish.py` (keyed by the model path after `ucucraft:fish/`, so a new fish needs a drawing there too); the worn rose gold tint is `ROSE_GOLD_TINT` in PackGenerator and must match `TINT` there, written by the same command. Check those consumers before changing item tags.

[Item definitions](src/main/resources/config.yml) · [Plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) · [Workspace map](https://github.com/ucucraft/ucucraft-map/blob/main/WORKSPACE_MAP.md)

Build from this checkout with Java 25 and `sh gradlew build`.

- Known bugs and what is still to test live in [TESTING.md](TESTING.md), one GitHub issue per entry. Add an entry when you find a bug or leave something untested, then run `scripts/sync_issues.py` from ucucraft/.github to open its issue.
