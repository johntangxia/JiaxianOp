package com.jiaxian.analytics.community.simulation;

import java.util.UUID;
import java.util.function.Supplier;

/** A batch is selected before the transaction obtains its first connection. */
public final class SimulationDataScope {
    record Selection(UUID id, boolean readOnly) {
        String schema() { return schemaName(id); }
    }

    private static final ThreadLocal<Selection> CURRENT = new ThreadLocal<>();
    private SimulationDataScope() {}

    public static <T> T read(UUID id, Supplier<T> work) { return execute(id, true, work); }

    public static <T> T write(UUID id, Supplier<T> work) { return execute(id, false, work); }

    static Selection current() { return CURRENT.get(); }

    static String schemaName(UUID id) { return "simulation_" + id.toString().replace("-", ""); }

    private static <T> T execute(UUID id, boolean readOnly, Supplier<T> work) {
        if (CURRENT.get() != null) throw new IllegalStateException("Nested simulation data scope");
        CURRENT.set(new Selection(id, readOnly));
        try {
            return work.get();
        } finally {
            CURRENT.remove();
        }
    }
}
