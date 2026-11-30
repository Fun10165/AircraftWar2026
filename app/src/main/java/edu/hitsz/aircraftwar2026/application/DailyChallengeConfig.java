package edu.hitsz.aircraftwar2026.application;

import java.io.Serializable;

/**
 * Optional runtime modifiers fetched from server /api/daily for Daily Challenge mode.
 */
public class DailyChallengeConfig implements Serializable {
    public String date = "";
    public String announcementTitle = "";
    public String announcementBody = "";
    public String challengeTitle = "";
    public String difficulty = "NORMAL";
    public double enemySpawnScale = 1.0;
    public double enemyHpScale = 1.0;
    public int bossScoreThreshold = 300;
    public double supplyDropBonus = 0.0;
}
