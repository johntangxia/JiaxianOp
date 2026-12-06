package com.jiaxian.analytics.community;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class ChannelCatalogTest {
    @Test void fixedDisplayOrderAndExistingAliases() {
        assertThat(ChannelCatalog.DEFINITIONS.stream().map(ChannelCatalog.Definition::label)).containsExactlyElementsOf(
            List.of("关注","推荐","热榜","直播","视频","AI学习","无线","计算","终端","华为云","战略","交付服务",
                "供应链","数通","ADN","服务软件","数据存储","半导体","云核","光","能源","智能汽车","AI研发",
                "知识产权","制造","质量","海外研究所","2012"));
        assertThat(ChannelCatalog.DEFINITIONS.get(2).storageName()).isEqualTo("热点");
        assertThat(ChannelCatalog.DEFINITIONS.get(14).storageName()).isEqualTo("自动驾驶网络ADN");
        assertThat(ChannelCatalog.DEFINITIONS.stream().filter(ChannelCatalog.Definition::domain)).hasSize(23);
    }
}
