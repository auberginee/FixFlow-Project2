package edu.cjlu.fixtflow.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Small in-process Observer implementation used to refresh dependent screens.
 */
public final class ApplicationEventBus {

    public enum ChangeType {
        VISITOR,
        REPAIRER,
        SESSION,
        JOB,
        ALL
    }

    private final List<Consumer<ChangeType>> listeners = new ArrayList<>();

    public void subscribe(Consumer<ChangeType> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener must not be null"));
    }

    public void publish(ChangeType changeType) {
        List.copyOf(listeners).forEach(listener -> listener.accept(changeType));
    }
}
