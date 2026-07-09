package com.afterglowui.engine.core.animation;

/**
 * Time-based animation: interpolates from→to over a fixed duration using an
 * {@link Easing}. Velocity is approximated by finite difference so it can hand
 * off to a spring if retargeted mid-flight.
 */
public final class DurationSpec implements AnimationSpec {
    private final float durationSeconds;
    private final Easing easing;

    public DurationSpec(float durationSeconds, Easing easing) {
        this.durationSeconds = Math.max(0.0001f, durationSeconds);
        this.easing = easing;
    }

    public static DurationSpec of(float seconds, Easing easing) {
        return new DurationSpec(seconds, easing);
    }

    @Override
    public AnimationSample sample(float time, float from, float to, float startVelocity) {
        if (time >= durationSeconds) {
            return new AnimationSample(to, 0f, true);
        }
        float t = time / durationSeconds;
        float eased = easing.ease(t);
        float value = from + (to - from) * eased;

        // Finite-difference velocity estimate (units/sec).
        float dt = 0.001f;
        float t2 = Math.min(1f, t + dt / durationSeconds);
        float value2 = from + (to - from) * easing.ease(t2);
        float velocity = (value2 - value) / dt;

        return new AnimationSample(value, velocity, false);
    }
}
