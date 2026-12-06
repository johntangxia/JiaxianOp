package com.jiaxian.analytics.community;

import com.jiaxian.analytics.domain.Channel;
import com.jiaxian.analytics.repository.ChannelRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class ChannelCatalog {
    record Definition(String key, String label, String storageName, boolean domain) {}
    public record Item(String key, long id, String label, String type, int sortOrder) {}

    static final List<Definition> DEFINITIONS = List.of(
        new Definition("following","关注","关注",false), new Definition("recommended","推荐","推荐",false),
        new Definition("trending","热榜","热点",false), new Definition("live","直播","直播",false),
        new Definition("video","视频","视频",false),
        domain("ai-learning","AI学习"), domain("wireless","无线"), domain("compute","计算"),
        domain("devices","终端"), domain("cloud","华为云"), domain("strategy","战略"),
        domain("delivery","交付服务"), domain("supply-chain","供应链"), domain("datacom","数通"),
        new Definition("adn","ADN","自动驾驶网络ADN",true), domain("service-software","服务软件"),
        domain("storage","数据存储"), domain("semiconductor","半导体"), domain("cloud-core","云核"),
        domain("optical","光"), domain("energy","能源"), domain("smart-car","智能汽车"),
        domain("ai-research","AI研发"), domain("ip","知识产权"), domain("manufacturing","制造"),
        domain("quality","质量"), domain("overseas","海外研究所"), domain("2012","2012")
    );

    private static Definition domain(String key, String label) {
        return new Definition(key, label, label, true);
    }

    private final ChannelRepository repository;

    public ChannelCatalog(ChannelRepository repository) {
        this.repository = repository;
    }

    public List<Item> list() {
        Map<String, Channel> saved = repository.findAll().stream()
            .filter(channel -> !Channel.CATEGORY_RETIRED.equals(channel.getCategory()))
            .collect(Collectors.toMap(Channel::getName, Function.identity()));
        return IntStream.range(0, DEFINITIONS.size()).mapToObj(index -> {
            Definition item = DEFINITIONS.get(index);
            Channel channel = saved.get(item.storageName());
            if (channel == null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "社区频道未初始化");
            return new Item(item.key(), channel.getId(), item.label(), item.domain() ? "DOMAIN" : "COMPOSITE", index);
        }).toList();
    }

    public Item require(String key) {
        return list().stream().filter(channel -> channel.key().equals(key)).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "频道不存在"));
    }

    public Item requireDomain(String key) {
        Item channel = require(key);
        if (!"DOMAIN".equals(channel.type())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择领域频道");
        }
        return channel;
    }
}
