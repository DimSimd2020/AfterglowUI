package com.afterglowui.engine.impl.mount;

import com.afterglowui.engine.core.cursor.Cursor;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Mouse;

import java.nio.IntBuffer;
import java.util.EnumMap;
import java.util.Map;

/**
 * Applies the engine's resolved {@link Cursor} as a native OS mouse cursor.
 * LWJGL 2 (Minecraft 1.7.10) exposes no standard system cursors, so the shapes
 * are built once from tiny procedural bitmaps (a pointing hand, an I-beam) and
 * cached. {@link Cursor#DEFAULT} restores the OS arrow.
 *
 * <p>All native calls are guarded: if the platform lacks cursor support or a
 * build fails, every method degrades to a no-op (the default arrow stays), so a
 * picky driver loses the custom cursor rather than crashing the GUI. The last
 * applied shape is tracked statically (there is one mouse) so we only hit the
 * native layer when the cursor actually changes.
 */
final class NativeCursors {

    private static final Map<Cursor, org.lwjgl.input.Cursor> CACHE =
            new EnumMap<Cursor, org.lwjgl.input.Cursor>(Cursor.class);
    private static boolean built;
    private static boolean supported;
    private static Cursor lastApplied;

    private NativeCursors() { }

    /** Apply the given cursor shape, if different from the last one applied. */
    static void apply(Cursor cursor) {
        if (cursor == null) cursor = Cursor.DEFAULT;
        if (cursor == lastApplied) return;
        ensureBuilt();
        if (!supported) return;
        try {
            Mouse.setNativeCursor(cursor == Cursor.DEFAULT ? null : CACHE.get(cursor));
            lastApplied = cursor;
        } catch (LWJGLException e) {
            // Leave the OS arrow; don't retry to avoid per-frame log spam.
            supported = false;
        }
    }

    private static void ensureBuilt() {
        if (built) return;
        built = true;
        supported = (org.lwjgl.input.Cursor.getCapabilities()
                & org.lwjgl.input.Cursor.CURSOR_ONE_BIT_TRANSPARENCY) != 0;
        if (!supported) return;
        try {
            // GRAB/GRABBING reuse the pointer hand; TEXT gets the I-beam.
            org.lwjgl.input.Cursor hand = build(HAND, 6, 1);
            org.lwjgl.input.Cursor beam = build(IBEAM, 6, 7);
            CACHE.put(Cursor.POINTER, hand);
            CACHE.put(Cursor.GRAB, hand);
            CACHE.put(Cursor.GRABBING, hand);
            CACHE.put(Cursor.TEXT, beam);
        } catch (Throwable t) {
            supported = false;
        }
    }

    /**
     * Build a 16×16 native cursor from a row-major mask: {@code 'W'} = white,
     * {@code 'B'} = black outline, anything else = transparent. The hotspot is
     * given in top-left pixel coords. LWJGL cursor images are bottom-up and the
     * hotspot y is measured from the bottom, so both are flipped here.
     */
    private static org.lwjgl.input.Cursor build(String[] mask, int hotX, int hotY)
            throws LWJGLException {
        final int W = 16, H = 16;
        IntBuffer pixels = org.lwjgl.BufferUtils.createIntBuffer(W * H);
        // Fill bottom-up: emit the last mask row first.
        for (int row = H - 1; row >= 0; row--) {
            String line = row < mask.length ? mask[row] : "";
            for (int col = 0; col < W; col++) {
                char c = col < line.length() ? line.charAt(col) : ' ';
                int argb;
                switch (c) {
                    case 'W': argb = 0xFFFFFFFF; break; // opaque white
                    case 'B': argb = 0xFF000000; break; // opaque black
                    default:  argb = 0x00000000; break; // transparent
                }
                pixels.put(argb);
            }
        }
        pixels.flip();
        int flippedHotY = H - 1 - hotY;
        return new org.lwjgl.input.Cursor(W, H, hotX, flippedHotY, 1, pixels, null);
    }

    // A pointing hand (index finger up); hotspot at the fingertip (6,1).
    private static final String[] HAND = {
            "                ",
            "      BB        ",
            "     BWWB       ",
            "     BWWB       ",
            "     BWWB       ",
            "     BWWB       ",
            "     BWWBBB     ",
            "     BWWWWWBB   ",
            "  BB BWWWWWWWB  ",
            " BWWBBWWWWWWWB  ",
            " BWWWWWWWWWWWB  ",
            " BWWWWWWWWWWB   ",
            "  BWWWWWWWWB    ",
            "  BWWWWWWWWB    ",
            "   BWWWWWWB     ",
            "   BBBBBBBB     ",
    };

    // A text I-beam; hotspot at its center (6,7).
    private static final String[] IBEAM = {
            "                ",
            "    BBBBB       ",
            "    BWWWB       ",
            "    BBWBB       ",
            "     BWB        ",
            "     BWB        ",
            "     BWB        ",
            "     BWB        ",
            "     BWB        ",
            "     BWB        ",
            "     BWB        ",
            "     BWB        ",
            "    BBWBB       ",
            "    BWWWB       ",
            "    BBBBB       ",
            "                ",
    };
}
