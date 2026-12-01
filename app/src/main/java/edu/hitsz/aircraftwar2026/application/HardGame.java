package edu.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.os.Handler;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.config.GameConfig;

public class HardGame extends BaseGame {

    private static final int PROGRESSION_INTERVAL = GameConfig.DIFFICULTY_INCREASE_INTERVAL_TICKS;

    public HardGame(Context context, Handler mainHandler) {
        super(context, Difficulty.HARD, mainHandler);
        this.enemySpawnCycle = 16.0;
        this.shootCycle = 19.0;
    }

    @Override
    protected int getBossHp() {
        return GameConfig.BOSS_ENEMY_HP + bossSpawnCount * GameConfig.HARD_BOSS_HP_INCREASE_PER_SPAWN;
    }

    @Override
    protected int getEnemyMaxNumber() {
        return 7;
    }

    @Override
    protected double getAceProbability() {
        return 0.12 + difficultyLevel * 0.02;
    }

    @Override
    protected double getSharpProbability() {
        return 0.18 + difficultyLevel * 0.02;
    }

    @Override
    protected void applyTimeProgression() {
        if (tickCount % PROGRESSION_INTERVAL != 0) {
            return;
        }
        if (difficultyLevel >= GameConfig.HARD_MAX_DIFFICULTY_LEVEL) {
            return;
        }
        difficultyLevel++;
        enemySpawnCycle = Math.max(9.0, 16.0 - difficultyLevel * 1.0);
        shootCycle = Math.max(12.0, 19.0 - difficultyLevel * 1.0);
    }

    @Override
    protected double getShootCycle() {
        return shootCycle;
    }

    @Override
    protected double getEnemySpawnCycle() {
        return enemySpawnCycle;
    }

    @Override
    protected int getEnemySpeedY(Class<? extends AbstractAircraft> enemyClass) {
        int baseSpeed = super.getEnemySpeedY(enemyClass);
        double factor = 1.0 + difficultyLevel * GameConfig.ENEMY_SPEED_LEVEL_SCALE;
        return (int) Math.round(baseSpeed * factor);
    }

    @Override
    protected int getEnemyHp(Class<? extends AbstractAircraft> enemyClass) {
        int baseHp = super.getEnemyHp(enemyClass);
        double factor = 1.0 + difficultyLevel * 0.20;
        return Math.max(1, (int) Math.round(baseHp * factor));
    }
}
