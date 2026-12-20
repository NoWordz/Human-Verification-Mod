package com.niuqu.humanverification;

import io.github.humbleui.skija.Image;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Image-upright questions only. Positive angles are clockwise in Skija. */
public final class RotationItems {
    private RotationItems() {}

    public record Item(String id, float correctionDegrees, boolean minecraft) {
        /** Caller owns the returned image. Load once per question, not per frame. */
        public Image load() throws IOException {
            byte[] bytes;
            try (InputStream stream = open()) {
                if (stream == null) throw new IOException("Missing rotation photo: " + id);
                bytes = stream.readAllBytes();
            }
            Image image;
            try {
                image = Image.makeDeferredFromEncodedBytes(bytes);
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid rotation image: " + id, e);
            }
            if (image == null) throw new IOException("Cannot decode rotation image: " + id);
            if (minecraft && image.getWidth() != image.getHeight()) {
                image.close();
                throw new IOException("Expected a single square item sprite: " + id);
            }
            return image;
        }

        private InputStream open() throws IOException {
            if (!minecraft) {
                return RotationItems.class.getResourceAsStream(
                        "/assets/humanverification/rotation/" + id + ".png");
            }
            var path = Identifier.withDefaultNamespace("textures/item/" + id + ".png");
            return Minecraft.getInstance().getResourceManager().open(path);
        }
    }

    /** Keep one per panel. Only successfully loaded items advance their own pool. */
    public static final class Deck {
        private final LinkedHashSet<Item> photos = new LinkedHashSet<>();
        private final LinkedHashSet<Item> sprites = new LinkedHashSet<>();

        /** Shuffle unseen items first, then fallbacks, keeping the last success at the end. */
        public List<Item> candidates(boolean real, Random rng) {
            var history = real ? photos : sprites;
            var result = new ArrayList<>(real ? REAL : MC);
            result.removeAll(history);
            Collections.shuffle(result, rng);
            int fallback = result.size();
            result.addAll(history);
            if (history.size() > 1) Collections.shuffle(result.subList(fallback, result.size() - 1), rng);
            return result;
        }

        /** Call after load succeeds. A repeat starts a new cycle of readable items. */
        public void accept(Item item) {
            var history = item.minecraft() ? sprites : photos;
            if (history.contains(item)) history.clear();
            history.add(item);
        }
    }

    public static final List<Item> REAL = List.of(
            new Item("psx", -16f, false),
            new Item("dualshock", -15f, false),
            new Item("gba", -20f, false),
            new Item("ds_blue", -11f, false),
            new Item("ds_stylus", -31f, false),
            new Item("sixaxis", -15f, false),
            new Item("game_boy", -20f, false),
            new Item("controller", -13f, false));

    public static final List<Item> MC = List.of(
            "sulfur_cube_bucket", "suspicious_stew", "armor_stand", "brewing_stand",
            "bell", "lantern", "soul_lantern", "copper_lantern",
            "oxidized_copper_lantern", "campfire", "soul_campfire", "bundle",
            "red_bundle", "blue_bundle", "minecart", "chest_minecart",
            "furnace_minecart", "hopper_minecart", "tnt_minecart", "command_block_minecart",
            "oak_sign", "spruce_hanging_sign", "oak_door", "iron_door",
            "cherry_door", "chainmail_helmet", "chainmail_chestplate",
            "chainmail_leggings", "chainmail_boots", "copper_helmet", "copper_chestplate",
            "copper_leggings", "copper_boots", "hopper", "cauldron",
            "dragon_breath", "ominous_bottle",
            "apple", "golden_apple", "bucket", "water_bucket",
            "lava_bucket", "milk_bucket", "powder_snow_bucket", "axolotl_bucket",
            "tropical_fish_bucket", "pufferfish_bucket", "cod_bucket", "salmon_bucket",
            "tadpole_bucket", "honey_bottle", "glass_bottle", "experience_bottle",
            "flower_pot", "cake", "mushroom_stew", "rabbit_stew",
            "beetroot_soup", "bowl", "totem_of_undying", "turtle_helmet",
            "diamond_helmet", "diamond_chestplate", "diamond_leggings", "diamond_boots",
            "iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots",
            "golden_helmet", "golden_chestplate", "golden_leggings", "golden_boots",
            "netherite_helmet", "netherite_chestplate", "netherite_leggings", "netherite_boots"
    ).stream().map(id -> new Item(id, 0f, true)).toList();
}
