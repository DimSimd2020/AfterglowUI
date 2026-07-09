package com.afterglowui.engine.core.animation;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays several specs back-to-back ("first A, then B, then C"). Each stage runs
 * for its own duration and animates from the previous stage's end value to its
 * own target, so you can script multi-step motion as one spec.
 */
public final class SequenceSpec implements AnimationSpec {

    private static final class Stage {
        final AnimationSpec spec;
        final float duration;
        final float target; // absolute target value at the end of this stage
        Stage(AnimationSpec spec, float duration, float target) {
            this.spec = spec;
            this.duration = duration;
            this.target = target;
        }
    }

    private final List<Stage> stages;
    private final float totalDuration;

    private SequenceSpec(List<Stage> stages) {
        this.stages = stages;
        float sum = 0f;
        for (Stage s : stages) sum += s.duration;
        this.totalDuration = sum;
    }

    public static Builder sequence() {
        return new Builder();
    }

    @Override
    public AnimationSample sample(float time, float from, float to, float startVelocity) {
        if (stages.isEmpty()) {
            return new AnimationSample(to, 0f, true);
        }
        float cursor = 0f;
        float segFrom = from;
        for (int i = 0; i < stages.size(); i++) {
            Stage stage = stages.get(i);
            float segEnd = cursor + stage.duration;
            float segTo = stage.target;
            if (time < segEnd || i == stages.size() - 1) {
                float local = time - cursor;
                AnimationSample s = stage.spec.sample(local, segFrom, segTo, i == 0 ? startVelocity : 0f);
                boolean lastStage = (i == stages.size() - 1);
                if (lastStage && time >= totalDuration) {
                    return new AnimationSample(segTo, 0f, true);
                }
                return new AnimationSample(s.value, s.velocity, false);
            }
            cursor = segEnd;
            segFrom = segTo;
        }
        return new AnimationSample(stages.get(stages.size() - 1).target, 0f, true);
    }

    /** Fluent builder for {@link SequenceSpec}. */
    public static final class Builder {
        private final List<Stage> stages = new ArrayList<Stage>();

        /** Append a stage that animates to {@code target} over {@code duration}
         *  using {@code spec}'s curve. */
        public Builder then(float target, float duration, AnimationSpec spec) {
            stages.add(new Stage(spec, duration, target));
            return this;
        }

        public Builder then(float target, float duration, Easing easing) {
            return then(target, duration, new DurationSpec(duration, easing));
        }

        public SequenceSpec build() {
            return new SequenceSpec(new ArrayList<Stage>(stages));
        }
    }
}
