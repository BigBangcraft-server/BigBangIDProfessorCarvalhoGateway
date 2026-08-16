package com.pedrodalben.bigbangid.professorcarvalho.professor.hud;

public record MilestoneAlert(
        String id,
        String title,
        String subtitle,
        String category,
        long achievedAtMillis
) {
    public static MilestoneAlert create(String title, String subtitle, String category, long now) {
        return new MilestoneAlert(category + ":" + title, title, subtitle, category, now);
    }
}
