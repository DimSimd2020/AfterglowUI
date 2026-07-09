package com.afterglowui.engine.core.event;

/**
 * A keyboard event. Carries the typed character (for text input) and the LWJGL
 * key code (for navigation/shortcuts), matching what Minecraft's
 * {@code keyTyped} surfaces on 1.7.10.
 */
public final class KeyboardEvent extends Event {
    public enum Type { KEY_DOWN }

    public final Type type;
    public final char character;
    public final int keyCode;

    public KeyboardEvent(Type type, char character, int keyCode) {
        this.type = type;
        this.character = character;
        this.keyCode = keyCode;
    }

    public static KeyboardEvent keyDown(char character, int keyCode) {
        return new KeyboardEvent(Type.KEY_DOWN, character, keyCode);
    }
}
