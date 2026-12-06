package com.jiaxian.analytics.community;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CommunityDemoCorpusTest {
    @Test void editorialCorpusHasDistinctContentAndMediaForEveryDomain() {
        var stories = CommunityDemoCorpus.stories();
        assertThat(stories).hasSize(460);
        assertThat(stories.stream().map(CommunityDemoCorpus.Story::key)).doesNotHaveDuplicates();
        assertThat(stories.stream().map(CommunityDemoCorpus.Story::title)).doesNotHaveDuplicates();
        for (var channel : ChannelCatalog.DEFINITIONS.stream().filter(ChannelCatalog.Definition::domain).toList()) {
            var domain = stories.stream().filter(story -> story.channel().equals(channel.key())).toList();
            assertThat(domain).hasSize(20).allMatch(story -> story.body().length() > 50);
            assertThat(domain.stream().filter(CommunityDemoCorpus.Story::video)).hasSize(5);
        }
        assertThat(stories.stream().filter(story -> story.featuredOrder() > 100))
            .hasSize(4).anyMatch(story -> story.images().size() == 3).anyMatch(story -> story.images().isEmpty())
            .anyMatch(story -> story.images().size() == 1 && !story.video()).anyMatch(CommunityDemoCorpus.Story::video);
    }
}
