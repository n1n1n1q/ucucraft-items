# UCUCraft Fishing agent guide

Paper plugin (Paper 26.4, Java 25) that replaces vanilla fishing. Start with `FishingPlugin`, then `catching/FishingListener` for the catch flow and `src/main/resources/fish.yml` for the kinds. The [design notes](docs/DESIGN.md) hold the progression intent and the decisions still open.

- `model/` is pure Java and unit-tested: catch table, tension game, stocks, sizes. Keep Bukkit out of it. `config/Settings` parses the four YAML files without a server, so `ConfigFilesTest` checks the bundled files.
- Items owns every fish, rod and bait ID, name, model and recipe; Fishing owns behavior keyed by those IDs. A new fish needs both repos. Items exposes `CustomItems` as a service for building stacks.
- Optional integrations live in `hook/`, one class per plugin, every call guarded with `catch (Throwable)`. Never name a Countries, Natural Resources or Weather type outside its hook.
- Templates and scrolls reuse the Skills tags `ucucraftskills:trim_pattern` and `ucucraftskills:scroll_class`. Every paper `pattern` in `treasure.yml` must exist in Skills `enchanting.table-patterns`. `fortune` is the old name of `mariner` and stays mapped there.
- Player text goes through `Lang` (`lang/en.yml`, `lang/uk.yml`; `LangFilesTest` keeps them in step). Action bars go through `ActionBars`.
- The tension bar defaults were tuned by simulating a player who reacts 0.2 s late: easy kinds land almost always, the hardest thrashers and darters on a plain rod rarely, and better rods close the gap. `ModelTest` keeps coarse bounds. Re-check the spread across rods and difficulties after changing `TensionGame` physics.
- Build and test with `sh gradlew build`.

[Plugin conventions](https://github.com/n1n1n1q/ucucraft-map/blob/main/CONVENTIONS.md) · [Workspace map](https://github.com/n1n1n1q/ucucraft-map/blob/main/WORKSPACE_MAP.md)
