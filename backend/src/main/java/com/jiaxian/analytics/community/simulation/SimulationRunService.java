package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.ChannelCatalog;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class SimulationRunService {
    private final SimulationRunStore store;
    private final ChannelCatalog channels;

    public SimulationRunService(SimulationRunStore store, ChannelCatalog channels) {
        this.store = store;
        this.channels = channels;
    }

    public SimulationRunStore.Run create(long owner, UUID requestKey, SimulationConfig config) {
        validate(config);
        return store.create(owner, requestKey, config);
    }
    public SimulationRunStore.Run rerun(long owner, UUID requestKey, UUID baseline) {
        return create(owner, requestKey, store.get(baseline).config());
    }
    public SimulationRunStore.Run cancel(UUID id) {
        store.get(id);
        store.requestCancel(id);
        return store.get(id);
    }
    public SimulationRunStore.Run archive(UUID id) {
        store.get(id);
        store.archive(id);
        return store.get(id);
    }
    public SimulationRunStore.Template saveTemplate(long owner, UUID id, String name, SimulationConfig config) {
        validate(config);
        return store.saveTemplate(owner,id,name,config);
    }

    private void validate(SimulationConfig config) {
        if (config == null) throw new ResponseStatusException(BAD_REQUEST, "任务参数必填");
        config.validateChannels(channels);
    }
}
