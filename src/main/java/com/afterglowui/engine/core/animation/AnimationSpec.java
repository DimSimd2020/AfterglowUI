package com.afterglowui.engine.core.animation;

/**
 * Stateless description of how to move from a start value to a target value.
 * Given the elapsed time, the endpoints, and the initial velocity at the moment
 * the animation began, it produces a {@link AnimationSample}. Keeping specs
 * stateless means the same spec can drive many animations.
 */
public interface AnimationSpec {
    /**
     * @param time        seconds elapsed since this animation started
     * @param from        start value
     * @param to          target value
     * @param startVelocity initial velocity (units/sec); enables smooth handoff
     *                      when retargeting a moving animation
     */
    AnimationSample sample(float time, float from, float to, float startVelocity);
}
