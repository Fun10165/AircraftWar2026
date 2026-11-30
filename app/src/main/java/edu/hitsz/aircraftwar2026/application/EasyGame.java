package edu.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.os.Handler;

import edu.hitsz.aircraftwar2026.config.GameConfig;

public class EasyGame extends BaseGame {

    public EasyGame(Context context, Handler mainHandler) {
        super(context, Difficulty.EASY, mainHandler);
    }

    @Override
    protected boolean shouldSpawnBoss() {
        return false;
    }

    @Override
    protected int getEnemyMaxNumber() {
        return 3;
    }

    @Override
    protected double getAceProbability() {
        return 0.0;
    }

    @Override
    protected double getSharpProbability() {
        return 0.05;
    }

    @Override
    protected double getEliteProbability() {
        return 0.15;
    }

    @Override
    protected double getEnemySpawnCycle() {
        return Math.max(GameConfig.MIN_ENEMY_SPAWN_CYCLE, GameConfig.ENEMY_SPAWN_CYCLE * 1.5);
    }
}
