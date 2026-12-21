package com.niuqu.humanverification;

import com.atom.lib.AtomLibRuntime;
import com.atom.lib.RuntimeHandle;
import com.atom.lib.font.FontRegistry;
import io.github.humbleui.skija.Font;
import java.util.concurrent.CompletableFuture;

/** Only immutable typefaces are shared. Each panel owns its mutable Font. */
final class PanelFonts {
    private static CompletableFuture<PanelFonts> pending;
    private final RuntimeHandle runtime = AtomLibRuntime.open("humanverification");
    private final FontRegistry registry;

    private PanelFonts() {
        try {
            registry = new FontRegistry(runtime);
            registry.registerDefaults();
        } catch (RuntimeException | Error failure) {
            runtime.close();
            throw failure;
        }
    }

    static void prepare() {
        if (pending == null) pending = CompletableFuture.supplyAsync(PanelFonts::new);
    }

    static Font open() {
        prepare();
        return pending.join().registry.openFont(FontRegistry.DEFAULT_REGULAR, HvTokens.TYPE_SIZE, "验");
    }

    static void shutdown() {
        if (pending != null) pending.thenAccept(fonts -> fonts.runtime.close());
    }
}
