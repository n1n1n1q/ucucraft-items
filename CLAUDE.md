# UCUCraft Items agent guide

Start with `src/main/resources/config.yml` and `UcucraftItemsPlugin`. Items owns item IDs and visuals, Skills supplies Blacksmith access, and WorldEvents places Enderstone deposits through the Items API. Check both consumers before changing item tags.

[Item definitions](src/main/resources/config.yml) · [Plugin conventions](https://github.com/ucucraft/ucucraft-map/blob/main/CONVENTIONS.md) · [Workspace map](https://github.com/ucucraft/ucucraft-map/blob/main/WORKSPACE_MAP.md)

Build from this checkout with Java 25 and `sh gradlew build`.
