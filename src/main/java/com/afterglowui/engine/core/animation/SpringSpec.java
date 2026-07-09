package com.afterglowui.engine.core.animation;

/**
 * Physics-based spring animation with a closed-form solution of the damped
 * harmonic oscillator. Crucially it honors {@code startVelocity}, so an
 * in-flight spring can be retargeted without a velocity discontinuity — the
 * smooth-interruption behavior Luminous's spring lacked.
 *
 * <p>Handles the under-damped (zeta &lt; 1), critically-damped (zeta == 1) and
 * over-damped (zeta &gt; 1) regimes separately for numerical stability.
 */
public final class SpringSpec implements AnimationSpec {
    private final float stiffness;   // k
    private final float damping;     // c
    private final float mass;        // m
    private final float restThreshold;

    public SpringSpec(float stiffness, float damping, float mass) {
        this.stiffness = stiffness;
        this.damping = damping;
        this.mass = mass;
        this.restThreshold = 0.01f;
    }

    /** Snappy default: stiffness 200, damping 26 (≈ critically damped), mass 1. */
    public static SpringSpec snappy() {
        return new SpringSpec(200f, 26f, 1f);
    }

    /** Gentle, slightly bouncy default. */
    public static SpringSpec gentle() {
        return new SpringSpec(120f, 14f, 1f);
    }

    @Override
    public AnimationSample sample(float time, float from, float to, float startVelocity) {
        float displacement = from - to;       // x0 relative to target
        float v0 = startVelocity;

        float omega0 = (float) Math.sqrt(stiffness / mass);          // natural freq
        float zeta = damping / (2f * (float) Math.sqrt(stiffness * mass)); // damping ratio

        float x;   // displacement at t (relative to target)
        float v;   // velocity at t

        if (zeta < 1f) {
            // Under-damped
            float omegaD = omega0 * (float) Math.sqrt(1f - zeta * zeta);
            float expTerm = (float) Math.exp(-zeta * omega0 * time);
            float c1 = displacement;
            float c2 = (v0 + zeta * omega0 * displacement) / omegaD;
            float cos = (float) Math.cos(omegaD * time);
            float sin = (float) Math.sin(omegaD * time);
            x = expTerm * (c1 * cos + c2 * sin);
            v = expTerm * (
                    (-zeta * omega0) * (c1 * cos + c2 * sin)
                    + omegaD * (-c1 * sin + c2 * cos));
        } else if (zeta == 1f) {
            // Critically damped
            float expTerm = (float) Math.exp(-omega0 * time);
            float c1 = displacement;
            float c2 = v0 + omega0 * displacement;
            x = (c1 + c2 * time) * expTerm;
            v = (c2 * expTerm) + (c1 + c2 * time) * (-omega0) * expTerm;
        } else {
            // Over-damped
            float sq = omega0 * (float) Math.sqrt(zeta * zeta - 1f);
            float r1 = -zeta * omega0 + sq;
            float r2 = -zeta * omega0 - sq;
            float c2 = (v0 - r1 * displacement) / (r2 - r1);
            float c1 = displacement - c2;
            float e1 = (float) Math.exp(r1 * time);
            float e2 = (float) Math.exp(r2 * time);
            x = c1 * e1 + c2 * e2;
            v = c1 * r1 * e1 + c2 * r2 * e2;
        }

        float value = to + x;
        boolean finished = Math.abs(x) < restThreshold && Math.abs(v) < restThreshold;
        if (finished) {
            return new AnimationSample(to, 0f, true);
        }
        return new AnimationSample(value, v, false);
    }
}
