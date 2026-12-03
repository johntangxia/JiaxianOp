package com.jiaxian.analytics.community.security;

public final class CommunityPolicy {
    public enum Access { MEMBER, OPERATIONS, OPERATOR, ADMIN, DISABLED, SIMULATION_READER, SIMULATION_OPERATOR }

    private CommunityPolicy() {}

    public static Access permission(String method, String path) {
        if (path.equals("/api/admin/simulator") || path.startsWith("/api/admin/simulator/")) return Access.DISABLED;
        if (path.equals("/api/admin") || path.startsWith("/api/admin/")) return Access.ADMIN;
        if (path.startsWith("/api/community/operations/simulations/")) {
            return method.equals("GET") || method.equals("HEAD") || path.equals("/api/community/operations/simulations/operator")
                ? Access.SIMULATION_READER : Access.SIMULATION_OPERATOR;
        }
        if (path.startsWith("/api/community/operations/")) return Access.OPERATIONS;
        if (path.startsWith("/api/community/")) return Access.MEMBER;
        return method.equals("GET") || method.equals("HEAD") ? Access.OPERATIONS : Access.OPERATOR;
    }
}
