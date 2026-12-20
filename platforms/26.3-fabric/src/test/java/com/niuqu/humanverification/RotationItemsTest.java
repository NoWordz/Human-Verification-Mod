package com.niuqu.humanverification;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RotationItemsTest {
    @Test void interleavedPoolsExhaustIndependently() {
        var deck = new RotationItems.Deck();
        var rng = new Random(1234);
        var photos = new HashSet<RotationItems.Item>();
        var sprites = new HashSet<RotationItems.Item>();
        for (int i = 0; i < 3 * RotationItems.MC.size(); i++) {
            for (boolean real : List.of(true, false)) {
                var pool = real ? RotationItems.REAL : RotationItems.MC;
                var seen = real ? photos : sprites;
                var options = deck.candidates(real, rng);
                assertEquals(pool.size(), options.size());
                assertEquals(new HashSet<>(pool), new HashSet<>(options));
                var next = options.getFirst();
                assertNotEquals(real, next.minecraft());
                assertTrue(seen.add(next));
                deck.accept(next);
                assertEquals(next, deck.candidates(real, rng).getLast());
                if (seen.size() == pool.size()) seen.clear();
            }
        }
    }

    @Test void failedLoadsDoNotConsumeItemsOrForceImmediateRepeats() {
        var deck = new RotationItems.Deck();
        var rng = new Random(42);
        var first = RotationItems.REAL.get(0);
        var second = RotationItems.REAL.get(1);
        var recovered = RotationItems.REAL.get(2);
        deck.accept(first);
        deck.accept(second);
        var options = deck.candidates(true, rng);
        assertTrue(options.indexOf(recovered) < options.indexOf(first));
        assertEquals(first, options.stream().filter(List.of(first, second)::contains).findFirst().orElseThrow());
        deck.accept(first);
        assertEquals(first, deck.candidates(true, rng).getLast());
    }

    @Test void photosHaveTransparentBackgroundAndVisibleSubject() throws Exception {
        for (var item : RotationItems.REAL) {
            var path = "/assets/humanverification/rotation/" + item.id() + ".png";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var image = ImageIO.read(stream);
                assertNotNull(image, path);
                var alpha = image.getAlphaRaster();
                assertNotNull(alpha, path);
                boolean transparent = false, opaque = false;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int value = alpha.getSample(x, y, 0);
                        transparent |= value == 0;
                        opaque |= value == 255;
                    }
                }
                assertTrue(transparent && opaque, path);
            }
        }
    }
}
