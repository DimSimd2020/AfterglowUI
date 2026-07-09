package com.afterglowui.engine.core.animation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Multi-point ("keyframe") animation. You declare values at fractional times in
 * [0,1] of the total duration, each segment carrying its own {@link Easing};
 * the spec interpolates through them in order. This expresses pulses, blinks
 * and multi-stage reveals that a single from→to spec cannot.
 *
 * <p>Endpoints are implicit: if no keyframe sits at t=0 the animation's
 * {@code from} is used, and if none sits at t=1 the {@code to} is used. So a
 * plain {@code keyframes(d).build()} still behaves like a duration tween.
 */
public final class KeyframesSpec implements AnimationSpec {

    private static final class Key {
        final float fraction;   // 0..1
        final float value;
        final boolean absolute; // true: use `value`; false: resolve from/to
        final Easing easingToHere; // easing of the segment ENDING at this key
        Key(float fraction, float value, boolean absolute, Easing easingToHere) {
            this.fraction = fraction;
            this.value = value;
            this.absolute = absolute;
            this.easingToHere = easingToHere;
        }
    }

    private final float duration;
    private final List<Key> keys;

    private KeyframesSpec(float duration, List<Key> keys) {
        this.duration = Math.max(0.0001f, duration);
        this.keys = keys;
    }

    public static Builder keyframes(float durationSeconds) {
        return new Builder(durationSeconds);
    }

    @Override
    public AnimationSample sample(float time, float from, float to, float startVelocity) {
        float t = time / duration;
        if (t >= 1f) {
            return new AnimationSample(resolve(keys.get(keys.size() - 1), from, to), 0f, true);
        }
        if (t < 0f) t = 0f;

        // Find the segment [prev, next) containing t.
        Key prev = keys.get(0);
        Key next = keys.get(keys.size() - 1);
        for (int i = 0; i < keys.size() - 1; i++) {
            Key a = keys.get(i);
            Key b = keys.get(i + 1);
            if (t >= a.fraction && t <= b.fraction) {
                prev = a;
                next = b;
                break;
            }
        }

        float span = next.fraction - prev.fraction;
        float localT = span <= 0f ? 1f : (t - prev.fraction) / span;
        float eased = next.easingToHere.ease(localT);

        float vPrev = resolve(prev, from, to);
        float vNext = resolve(next, from, to);
        float value = vPrev + (vNext - vPrev) * eased;

        // Finite-difference velocity for smooth handoff if retargeted.
        float dt = 0.001f;
        float t2 = Math.min(1f, t + dt / duration);
        float v2 = sampleValueAt(t2, from, to);
        float velocity = (v2 - value) / dt;

        return new AnimationSample(value, velocity, false);
    }

    private float sampleValueAt(float t, float from, float to) {
        Key prev = keys.get(0);
        Key next = keys.get(keys.size() - 1);
        for (int i = 0; i < keys.size() - 1; i++) {
            Key a = keys.get(i);
            Key b = keys.get(i + 1);
            if (t >= a.fraction && t <= b.fraction) { prev = a; next = b; break; }
        }
        float span = next.fraction - prev.fraction;
        float localT = span <= 0f ? 1f : (t - prev.fraction) / span;
        float eased = next.easingToHere.ease(localT);
        float vPrev = resolve(prev, from, to);
        float vNext = resolve(next, from, to);
        return vPrev + (vNext - vPrev) * eased;
    }

    private static float resolve(Key k, float from, float to) {
        if (k.absolute) return k.value;
        return k.fraction <= 0f ? from : to;
    }

    /** Fluent builder for {@link KeyframesSpec}. */
    public static final class Builder {
        private final float duration;
        private final List<Key> keys = new ArrayList<Key>();

        Builder(float duration) {
            this.duration = duration;
        }

        /** Absolute value at fraction {@code f} of the duration, with the easing
         *  used for the segment leading into this keyframe. */
        public Builder at(float f, float value, Easing easingToHere) {
            keys.add(new Key(clamp01(f), value, true, easingToHere));
            return this;
        }

        public Builder at(float f, float value) {
            return at(f, value, Easing.EASE_IN_OUT);
        }

        public KeyframesSpec build() {
            List<Key> sorted = new ArrayList<Key>(keys);
            // Ensure implicit endpoints exist (resolve to from/to at sample time).
            boolean hasStart = false, hasEnd = false;
            for (Key k : sorted) {
                if (k.fraction <= 0f) hasStart = true;
                if (k.fraction >= 1f) hasEnd = true;
            }
            if (!hasStart) sorted.add(new Key(0f, 0f, false, Easing.LINEAR));
            if (!hasEnd) sorted.add(new Key(1f, 0f, false, Easing.EASE_IN_OUT));
            Collections.sort(sorted, new Comparator<Key>() {
                @Override public int compare(Key a, Key b) {
                    return Float.compare(a.fraction, b.fraction);
                }
            });
            return new KeyframesSpec(duration, sorted);
        }

        private static float clamp01(float v) {
            return v < 0f ? 0f : (v > 1f ? 1f : v);
        }
    }
}
