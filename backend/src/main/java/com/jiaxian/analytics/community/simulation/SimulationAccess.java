package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Component
public class SimulationAccess {
    private static final String GRANT = "jiaxian.simulations.operator";
    private final boolean enabled;
    private final boolean configured;
    private final byte[] keyHash;

    public SimulationAccess(@Value("${community.simulations.enabled:false}") boolean enabled,
                            @Value("${community.simulations.operator-key:}") String operatorKey) {
        this.enabled = enabled;
        configured = operatorKey.length() >= 24;
        keyHash = hash(operatorKey);
    }

    public boolean enabled() { return enabled; }

    public boolean available(CommunityViewer.Member member) { return enabled && member != null && member.demo(); }

    public boolean canOperate(HttpServletRequest request, CommunityViewer.Member member) {
        var session = request.getSession(false);
        return available(member) && (member.operator() || configured && session != null
            && session.getAttribute(GRANT) instanceof byte[] grant && MessageDigest.isEqual(grant, keyHash));
    }

    public boolean unlock(HttpServletRequest request, CommunityViewer.Member member, String key) {
        if (!available(member) || !configured || key == null || key.length() > 256
            || !MessageDigest.isEqual(keyHash, hash(key))) return false;
        request.changeSessionId();
        request.getSession().setAttribute(GRANT, keyHash.clone());
        return true;
    }

    private static byte[] hash(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }
}
