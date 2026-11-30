package edu.hitsz.aircraftwar2026.application;

/**
 * Decoupled audio callback interface so BaseGame stays cleanly separated from Android audio APIs.
 */
public interface GameAudioCallback {
    void onStartBgm();
    void onStartBossBgm();
    void onStopBossBgmAndResume();
    void onStopAllLoopMusic();
    void onBulletHit();
    void onBombExplosion();
    void onGetSupply();
    void onGameOver();
}
