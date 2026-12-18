package net.ucucraft.items.pack;

import org.bukkit.plugin.Plugin;
import net.ucucraft.items.item.ItemDef;
import net.ucucraft.items.ore.OreBlocks;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Generates a self-contained resource pack for the custom items.
 * <p>
 * Textures are read from the drop-in folder {@code plugins/UcucraftItems/textures/}
 * so they can be replaced with real artwork. On first run that folder is seeded
 * with simple procedural placeholders that show the expected filenames and sizes;
 * replace them and run {@code /items pack} again.
 */
public final class PackGenerator {

    private static final Color BASE = new Color(0xE8, 0xA5, 0x98);
    private static final Color LIGHT = new Color(0xF7, 0xC9, 0xBC);
    private static final Color DARK = new Color(0xC9, 0x86, 0x76);
    private static final Color METAL = new Color(0xB8, 0xC0, 0xC8);

    /** Item ids that get a flat inventory model (textures/item/&lt;id&gt;.png). */
    private static final List<String> ITEM_ICONS =
            List.of("rose_gold_ingot", "rose_gold_alloy", "lockpick", "blacksmith_hammer",
                    "rose_gold_helmet", "rose_gold_chestplate", "rose_gold_leggings", "rose_gold_boots");

    private final Plugin plugin;
    private final String namespace;

    /** Texture path (relative to the textures/ folder) -> placeholder renderer. */
    private final Map<String, Supplier<BufferedImage>> textures = new LinkedHashMap<>();
    /** Model path -> item definition, for items that declare a placeholder shape. */
    private final Map<String, ItemDef> drawn = new LinkedHashMap<>();

    public PackGenerator(Plugin plugin, String namespace, java.util.Collection<ItemDef> defs) {
        this.plugin = plugin;
        this.namespace = namespace;
        for (ItemDef def : defs) {
            if (def.placeholderShape() == null || def.itemModel() == null
                    || !def.itemModel().getNamespace().equals(namespace)) {
                continue;
            }
            String path = def.itemModel().getKey();
            drawn.put(path, def);
            textures.put("item/" + path + ".png", () -> Placeholders.draw(def.placeholderShape(), def.placeholderColors()));
        }
        for (String mineral : OreBlocks.MINERALS) {
            textures.put("block/enderstone_" + mineral + "_ore.png", () -> oreTexture(mineral));
        }
        textures.put("item/rose_gold_ingot.png", this::ingot);
        textures.put("item/rose_gold_alloy.png", this::alloy);
        textures.put("item/blacksmith_hammer.png", this::hammer);
        textures.put("item/lockpick.png", this::lockpick);
        textures.put("item/rose_gold_helmet.png", () -> silhouette(2, 3, 13, 8));
        textures.put("item/rose_gold_chestplate.png", () -> silhouette(3, 3, 12, 13));
        textures.put("item/rose_gold_leggings.png", () -> silhouette(4, 6, 11, 14));
        textures.put("item/rose_gold_boots.png", () -> silhouette(3, 10, 12, 14));
        textures.put("entity/equipment/humanoid/rose_gold.png", this::armorLayer);
        textures.put("entity/equipment/humanoid_leggings/rose_gold.png", this::armorLayer);
    }

    public File generate() throws IOException {
        Path input = seedInputTextures();

        Path root = plugin.getDataFolder().toPath().resolve("resourcepack");
        deleteRecursively(root);
        Path assets = root.resolve("assets").resolve(namespace);
        Files.createDirectories(assets);

        writeMcMeta(root);
        for (String id : ITEM_ICONS) {
            writeItemModel(assets, id);
        }
        for (Map.Entry<String, ItemDef> entry : drawn.entrySet()) {
            String path = entry.getKey();
            String parent = "rod".equals(entry.getValue().placeholderShape())
                    ? "minecraft:item/handheld_rod" : "minecraft:item/generated";
            write(assets.resolve("items/" + path + ".json"), """
                    { "model": { "type": "minecraft:model", "model": "%s:item/%s" } }
                    """.formatted(namespace, path));
            write(assets.resolve("models/item/" + path + ".json"), """
                    { "parent": "%s", "textures": { "layer0": "%s:item/%s" } }
                    """.formatted(parent, namespace, path));
        }
        for (String mineral : OreBlocks.MINERALS) {
            String id = "enderstone_" + mineral + "_ore";
            write(assets.resolve("items/" + id + ".json"),
                    "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + namespace + ":block/" + id + "\"}}");
            write(assets.resolve("models/block/" + id + ".json"),
                    "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"" + namespace + ":block/" + id + "\"}}");
        }
        writeEquipmentDefinition(assets);

        // Copy the drop-in textures into the pack.
        Path packTextures = assets.resolve("textures");
        for (String relative : textures.keySet()) {
            Path source = input.resolve(relative);
            Path target = packTextures.resolve(relative);
            Files.createDirectories(target.getParent());
            Files.copy(source, target);
        }

        copyBundled(root);

        File zip = new File(plugin.getDataFolder(), "UcucraftItems-Pack.zip");
        zip(root, zip.toPath());
        return zip;
    }

    /**
     * Models drawn with the mob art kit (art/items.py in ucucraft-mobs): hats, tools, clothes and their
     * equipment layers. Listed in pack/files.txt; JSON is rewritten to the configured namespace.
     */
    private void copyBundled(Path root) throws IOException {
        List<String> files;
        try (var in = plugin.getResource("pack/files.txt")) {
            if (in == null) return;
            files = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().map(String::trim).filter(l -> !l.isEmpty()).toList();
        }
        for (String file : files) {
            try (var in = plugin.getResource("pack/" + file)) {
                if (in == null) {
                    plugin.getLogger().warning("Bundled pack file missing: " + file);
                    continue;
                }
                byte[] data = in.readAllBytes();
                String target = file.replace("assets/ucucraft/", "assets/" + namespace + "/");
                if (file.endsWith(".json") && !"ucucraft".equals(namespace)) {
                    data = new String(data, StandardCharsets.UTF_8).replace("\"ucucraft:", "\"" + namespace + ":")
                            .getBytes(StandardCharsets.UTF_8);
                }
                Path path = root.resolve(target);
                // A drop-in texture of the same path wins over the drawn one.
                if (Files.exists(path)) continue;
                Files.createDirectories(path.getParent());
                Files.write(path, data);
            }
        }
    }

    /** Ensures the drop-in textures/ folder exists and has a file for every id. */
    private Path seedInputTextures() throws IOException {
        Path input = plugin.getDataFolder().toPath().resolve("textures");
        Files.createDirectories(input);
        Path readme = input.resolve("README.txt");
        if (!Files.exists(readme)) {
            Files.writeString(readme, """
                    Drop your own PNG textures in here (keep the same paths and file names),
                    then run /items pack again. Item icons are 16x16; the two armor layer
                    files under entity/equipment are 64x32. Missing files are re-created as
                    placeholders automatically.
                    """, StandardCharsets.UTF_8);
        }
        for (Map.Entry<String, Supplier<BufferedImage>> entry : textures.entrySet()) {
            Path file = input.resolve(entry.getKey());
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                ImageIO.write(entry.getValue().get(), "png", file.toFile());
            }
        }
        return input;
    }

    private void writeMcMeta(Path root) throws IOException {
        write(root.resolve("pack.mcmeta"), """
                {
                  "pack": {
                    "description": "UcucraftItems custom item textures",
                    "min_format": [104, 0],
                    "max_format": [104, 0]
                  }
                }
                """);
    }

    private void writeItemModel(Path assets, String id) throws IOException {
        write(assets.resolve("items/" + id + ".json"), """
                { "model": { "type": "minecraft:model", "model": "%s:item/%s" } }
                """.formatted(namespace, id));
        write(assets.resolve("models/item/" + id + ".json"), """
                { "parent": "minecraft:item/generated", "textures": { "layer0": "%s:item/%s" } }
                """.formatted(namespace, id));
    }

    private void writeEquipmentDefinition(Path assets) throws IOException {
        write(assets.resolve("equipment/rose_gold.json"), """
                {
                  "layers": {
                    "humanoid": [ { "texture": "%s:rose_gold" } ],
                    "humanoid_leggings": [ { "texture": "%s:rose_gold" } ]
                  }
                }
                """.formatted(namespace, namespace));
    }

    // --- procedural placeholder textures -------------------------------------

    private BufferedImage ingot() {
        BufferedImage img = blank();
        Graphics2D g = img.createGraphics();
        g.setColor(DARK);
        g.fillRect(3, 6, 10, 6);
        g.setColor(BASE);
        g.fillRect(4, 6, 9, 5);
        g.setColor(LIGHT);
        g.fillRect(5, 6, 7, 2);
        g.dispose();
        return img;
    }

    private BufferedImage alloy() {
        BufferedImage img = blank();
        int[][] pixels = {{5, 5}, {6, 4}, {8, 5}, {4, 7}, {6, 7}, {9, 7}, {7, 9}, {10, 8}, {5, 9}};
        for (int[] p : pixels) {
            block(img, p[0], p[1], 2, 2, BASE);
        }
        block(img, 6, 5, 1, 1, LIGHT);
        block(img, 9, 8, 1, 1, DARK);
        return img;
    }

    private BufferedImage oreTexture(String mineral) {
        int rgb = switch (mineral) {
            case "diamond" -> 0x48d8ca;
            case "gold" -> 0xfab52e;
            case "iron" -> 0xb5846d;
            case "redstone" -> 0xcc3644;
            default -> 0x414052;
        };
        var random = new java.util.Random(mineral.hashCode());
        BufferedImage img = blank();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int shade = random.nextInt(18) + ((x + y / 2) % 6 == 0 ? 15 : 0);
                img.setRGB(x, y, new Color(228 - shade, 230 - shade, 174 - shade).getRGB());
            }
        }
        Color crystal = new Color(rgb);
        for (int[] cell : new int[][]{{1, 1}, {8, 0}, {4, 6}, {10, 7}, {1, 11}, {8, 12}}) {
            int x = cell[0] + random.nextInt(3), y = cell[1] + random.nextInt(2);
            block(img, x, y + 1, 3, 2, crystal.darker());
            block(img, x + 1, y, 2, 2, crystal);
            block(img, x + 1, y, 1, 1, crystal.brighter());
        }
        return img;
    }

    private BufferedImage hammer() {
        BufferedImage img = blank();
        block(img, 7, 6, 2, 9, new Color(0x85, 0x59, 0x35));
        block(img, 3, 2, 10, 5, METAL);
        block(img, 3, 2, 10, 1, Color.WHITE);
        return img;
    }

    private BufferedImage lockpick() {
        BufferedImage img = blank();
        for (int i = 0; i < 8; i++) {
            block(img, 4 + i, 11 - i, 1, 1, METAL);
        }
        block(img, 3, 12, 2, 2, DARK);
        block(img, 11, 3, 1, 2, LIGHT);
        return img;
    }

    private BufferedImage silhouette(int x1, int y1, int x2, int y2) {
        BufferedImage img = blank();
        Graphics2D g = img.createGraphics();
        g.setColor(DARK);
        g.fillRect(x1, y1, x2 - x1, y2 - y1);
        g.setColor(BASE);
        g.fillRect(x1 + 1, y1 + 1, Math.max(1, x2 - x1 - 2), Math.max(1, y2 - y1 - 2));
        g.dispose();
        return img;
    }

    private BufferedImage armorLayer() {
        BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(BASE);
        g.fillRect(0, 0, 64, 32);
        g.setColor(DARK);
        g.fillRect(0, 16, 64, 1);
        g.dispose();
        return img;
    }

    private BufferedImage blank() {
        return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
    }

    private void block(BufferedImage img, int x, int y, int w, int h, Color color) {
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(x, y, w, h);
        g.dispose();
    }

    // --- io helpers ----------------------------------------------------------

    private void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path path : (Iterable<Path>) paths.sorted(java.util.Comparator.reverseOrder())::iterator) {
                Files.delete(path);
            }
        }
    }

    private void zip(Path source, Path target) throws IOException {
        // Sorted entries with a fixed timestamp: identical inputs give an identical zip and hash,
        // so players only download the pack again when its contents change.
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(target.toFile()));
             Stream<Path> paths = Files.walk(source)) {
            for (Path path : (Iterable<Path>) paths.filter(Files::isRegularFile).sorted()::iterator) {
                ZipEntry entry = new ZipEntry(source.relativize(path).toString().replace('\\', '/'));
                entry.setTime(315532800000L); // 1980-01-01, the earliest time a zip can store
                zos.putNextEntry(entry);
                Files.copy(path, zos);
                zos.closeEntry();
            }
        }
    }
}
