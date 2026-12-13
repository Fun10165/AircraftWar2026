package edu.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.os.Handler;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.config.GameConfig;

public class NormalGame extends BaseGame {

    private static final int PROGRESSION_INTERVAL = GameConfig.DIFFICULTY_INCREASE_INTERVAL_TICKS;

    public NormalGame(Context context, Handler mainHandler) {
        super(context, Difficulty.NORMAL, mainHandler);
        this.enemySpawnCycle = 20.0;
        this.shootCycle = 24.0;
    }

    @Override
    protected int getEnemyMaxNumber() {
        return 5;
    }

    @Override
    protected int getBossHp() {
        return GameConfig.BOSS_ENEMY_HP;
    }

    @Override
    protected void applyTimeProgression() {
        if (tickCount % PROGRESSION_INTERVAL != 0) {
            return;
        }
        if (difficultyLevel >= GameConfig.NORMAL_MAX_DIFFICULTY_LEVEL) {
            return;
        }
        difficultyLevel++;
        enemySpawnCycle = Math.max(11.0, 20.0 - difficultyLevel * 1.5);
        shootCycle = Math.max(16.0, 24.0 - difficultyLevel * 1.5);
    }

    @Override
    protected int getEnemySpeedY(Class<? extends AbstractAircraft> enemyClass) {
        int baseSpeed = super.getEnemySpeedY(enemyClass);
        double factor = 1.0 + difficultyLevel * 0.08;
        return (int) Math.round(baseSpeed * factor);
    }

    @Override
    protected int getEnemyHp(Class<? extends AbstractAircraft> enemyClass) {
        int baseHp = super.getEnemyHp(enemyClass);
        double factor = 1.0 + difficultyLevel * GameConfig.ENEMY_HP_LEVEL_SCALE;
        return Math.max(1, (int) Math.round(baseHp * factor));
    }
}
