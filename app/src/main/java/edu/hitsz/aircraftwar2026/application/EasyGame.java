package edu.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.os.Handler;

public class EasyGame extends BaseGame {

    public EasyGame(Context context, Handler mainHandler) {
        super(context, Difficulty.EASY, mainHandler);
        this.enemySpawnCycle = 26.0;
        this.shootCycle = 32.0;
    }

    @Override
    protected boolean shouldSpawnBoss() {
        return false;
    }

    @Override
    protected int getEnemyMaxNumber() {
        return 4;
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
        return enemySpawnCycle;
    }

    @Override
    protected double getShootCycle() {
        return shootCycle;
    }
}
