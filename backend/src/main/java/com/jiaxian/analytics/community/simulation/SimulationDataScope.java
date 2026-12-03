package com.jiaxian.analytics.community.simulation;

import java.util.UUID;
import java.time.LocalDate;
import java.util.function.Supplier;

/** A batch is selected before the transaction obtains its first connection. */
public final class SimulationDataScope {
    record Selection(UUID id, boolean readOnly, LocalDate asOf) {
        String schema() { return schemaName(id); }
    }

    private static final ThreadLocal<Selection> CURRENT = new ThreadLocal<>();
    private SimulationDataScope() {}

    public static <T> T read(UUID id, Supplier<T> work) { return read(id, null, work); }

    public static <T> T read(UUID id, LocalDate asOf, Supplier<T> work) {
        return execute(new Selection(id, true, asOf), work);
    }

    static Scope beginRead(UUID id, LocalDate asOf) {
        return begin(new Selection(id,true,asOf));
    }

    public static LocalDate asOf() {
        var selection = CURRENT.get();
        return selection == null ? null : selection.asOf;
    }

    public static <T> T write(UUID id, Supplier<T> work) { return execute(new Selection(id, false, null), work); }

    static Selection current() { return CURRENT.get(); }

    static String schemaName(UUID id) { return "simulation_" + id.toString().replace("-", ""); }

    private static <T> T execute(Selection selection, Supplier<T> work) {
        try (var ignored = begin(selection)) {
            return work.get();
        }
    }

    private static Scope begin(Selection selection) {
        if (CURRENT.get() != null) throw new IllegalStateException("Nested simulation data scope");
        CURRENT.set(selection);
        return new Scope();
    }

    static final class Scope implements AutoCloseable {
        @Override public void close() { CURRENT.remove(); }
    }
}
