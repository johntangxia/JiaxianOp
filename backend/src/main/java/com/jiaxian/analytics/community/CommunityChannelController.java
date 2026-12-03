package com.jiaxian.analytics.community;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
public class CommunityChannelController {
    private final ChannelCatalog catalog;

    public CommunityChannelController(ChannelCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/community/channels")
    public List<ChannelCatalog.Item> channels() {
        return catalog.list();
    }
}
