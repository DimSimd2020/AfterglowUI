package com.afterglowui.engine.core.animation;

/**
 * A normalized easing curve: maps progress {@code t} in [0,1] to an eased value
 * (usually in [0,1]). Used by duration-based animations.
 */
public interface Easing {
    float ease(float t);

    Easing LINEAR = new Easing() {
        @Override public float ease(float t) { return t; }
    };

    Easing EASE_IN = new Easing() {
        @Override public float ease(float t) { return t * t; }
    };

    Easing EASE_OUT = new Easing() {
        @Override public float ease(float t) { return t * (2f - t); }
    };

    Easing EASE_IN_OUT = new Easing() {
        @Override public float ease(float t) {
            return t < 0.5f ? 2f * t * t : -1f + (4f - 2f * t) * t;
        }
    };

    Easing EASE_IN_CUBIC = new Easing() {
        @Override public float ease(float t) { return t * t * t; }
    };

    Easing EASE_OUT_CUBIC = new Easing() {
        @Override public float ease(float t) {
            float f = t - 1f;
            return f * f * f + 1f;
        }
    };

    Easing EASE_IN_OUT_CUBIC = new Easing() {
        @Override public float ease(float t) {
            if (t < 0.5f) return 4f * t * t * t;
            float f = 2f * t - 2f;
            return 0.5f * f * f * f + 1f;
        }
    };
}
