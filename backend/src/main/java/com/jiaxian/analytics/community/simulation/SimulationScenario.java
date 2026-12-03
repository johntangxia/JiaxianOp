package com.jiaxian.analytics.community.simulation;

public enum SimulationScenario {
    TRAFFIC("外部导流与流向", "查看外部入口、站内去向和继续浏览"),
    DISCUSSION("专家讨论与回访", "模拟专家首答、回复和读者回访"),
    IMPROVEMENT("频道差距与改进对比", "保存基线，再调整一个运营变量");

    private final String label;
    private final String description;

    SimulationScenario(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() { return label; }
    public String description() { return description; }
}
