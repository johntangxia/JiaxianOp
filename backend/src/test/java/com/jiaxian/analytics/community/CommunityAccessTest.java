package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityPolicy;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class CommunityAccessTest {
    @Test void authorizationDistinguishesReadingAndManagement() {
        assertThat(CommunityPolicy.permission("GET","/api/community/operations/visit-flow")).isEqualTo(CommunityPolicy.Access.OPERATIONS);
        assertThat(CommunityPolicy.permission("GET","/api/users/1")).isEqualTo(CommunityPolicy.Access.OPERATIONS);
        assertThat(CommunityPolicy.permission("POST","/api/growth/tasks")).isEqualTo(CommunityPolicy.Access.OPERATOR);
        assertThat(CommunityPolicy.permission("GET","/api/admin/playbook")).isEqualTo(CommunityPolicy.Access.ADMIN);
        assertThat(CommunityPolicy.permission("POST","/api/admin/simulator/backfill")).isEqualTo(CommunityPolicy.Access.DISABLED);
        assertThat(CommunityPolicy.permission("PUT","/api/community/contents/1/reaction")).isEqualTo(CommunityPolicy.Access.MEMBER);
    }
}
