package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "community.simulations.enabled", havingValue = "true")
public class SimulationRunWorker {
    private static final Logger LOG = LoggerFactory.getLogger(SimulationRunWorker.class);
    private final SimulationRunStore store;
    private final SimulationSchemaManager schemas;
    private final SimulationEventWriter writer;
    private final CommunityViewer viewers;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> new Thread(r,"community-simulation"));
    private final AtomicBoolean scheduled = new AtomicBoolean();

    public SimulationRunWorker(SimulationRunStore store, SimulationSchemaManager schemas, SimulationEventWriter writer, CommunityViewer viewers) {
        this.store = store;
        this.schemas = schemas;
        this.writer = writer;
        this.viewers = viewers;
    }

    @Scheduled(fixedDelayString = "${community.simulations.poll-ms:1500}")
    void poll() {
        if (!viewers.demo() || !scheduled.compareAndSet(false,true)) return;
        executor.execute(() -> {
            try {
                runNext();
            } catch (RuntimeException error) {
                LOG.error("Simulation dispatch failed",error);
            } finally {
                scheduled.set(false);
            }
        });
    }

    @PreDestroy void stopExecutor() { executor.shutdown(); }

    public void runNext() {
        store.withDispatcher(() -> {
            var run = store.next();
            if (run != null) execute(run);
        });
    }

    private void execute(SimulationRunStore.Run run) {
        UUID id = run.runId();
        try {
            store.start(id);
            if (stop(id)) return;
            schemas.prepare(id);
            writer.generate(id,run.config());
            if (stop(id)) return;
            store.progress(id,"projecting",30);
            long original = Math.max(1,writer.pending(id));
            long processed = 0;
            int count;
            while ((count = writer.project(id,200)) > 0) {
                if (stop(id)) return;
                processed += count;
                store.progress(id,"projecting",30 + (int)Math.min(63,processed * 63 / original));
            }
            store.progress(id,"checking",95);
            if (!stop(id)) store.succeed(id,writer.summarize(id,run.config()));
        } catch (RuntimeException error) {
            LOG.error("Simulation {} failed",id,error);
            store.failed(id);
        }
    }

    private boolean stop(UUID id) {
        if (!store.get(id).cancelRequested()) return false;
        store.finishCancelled(id);
        return true;
    }
}
