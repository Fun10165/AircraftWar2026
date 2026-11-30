package edu.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.os.Handler;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.config.GameConfig;

public class HardGame extends BaseGame {

    private static final int PROGRESSION_INTERVAL = GameConfig.DIFFICULTY_INCREASE_INTERVAL_TICKS;

    public HardGame(Context context, Handler mainHandler) {
        super(context, Difficulty.HARD, mainHandler);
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
        return GameConfig.ACE_ENEMY_PROBABILITY + difficultyLevel * 0.02;
    }

    @Override
    protected double getSharpProbability() {
        return GameConfig.SHARP_ENEMY_PROBABILITY + difficultyLevel * 0.02;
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
        enemySpawnCycle = Math.max(GameConfig.MIN_ENEMY_SPAWN_CYCLE,
                GameConfig.ENEMY_SPAWN_CYCLE - difficultyLevel * 2.0);
        shootCycle = Math.max(GameConfig.MIN_SHOOT_CYCLE,
                GameConfig.SHOOT_CYCLE - difficultyLevel * 1.5);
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
        double factor = 1.0 + difficultyLevel * GameConfig.ENEMY_SPEED_LEVEL_SCALE * 1.5;
        return (int) Math.round(baseSpeed * factor);
    }

    @Override
    protected int getEnemyHp(Class<? extends AbstractAircraft> enemyClass) {
        int baseHp = super.getEnemyHp(enemyClass);
        double factor = 1.0 + difficultyLevel * GameConfig.ENEMY_HP_LEVEL_SCALE * 1.5;
        return Math.max(1, (int) Math.round(baseHp * factor));
    }
}
