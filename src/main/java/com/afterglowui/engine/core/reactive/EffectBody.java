package com.afterglowui.engine.core.reactive;

/**
 * Body of an {@link Effect}. Reads of reactive sources inside become the
 * effect's dependencies. Register teardown work via {@code scope.onCleanup(..)};
 * it runs before each re-execution and on dispose — this is the lifecycle hook
 * Luminous lacked.
 */
public interface EffectBody {
    void run(EffectScope scope);

    interface EffectScope {
        void onCleanup(Runnable cleanup);
    }
}
