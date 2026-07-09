package com.afterglowui.engine.core.reactive;

/** A disposable link. Returned by subscriptions and effect handles. */
public interface Subscription {
    void dispose();

    Subscription NONE = new Subscription() {
        @Override public void dispose() { }
    };
}
