package com.niuqu.humanverification;

import io.github.humbleui.skija.Image;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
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

    public static final List<Item> REAL = List.of(
            new Item("game_boy", -20f, false),
            new Item("controller", -13f, false));

    public static final List<Item> MC = List.of(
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
