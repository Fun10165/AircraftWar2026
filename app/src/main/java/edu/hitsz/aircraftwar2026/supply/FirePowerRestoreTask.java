package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.config.GameConfig;

public class FirePowerRestoreTask implements Runnable {

    private final int effectVersion;

    public FirePowerRestoreTask(int effectVersion) {
        this.effectVersion = effectVersion;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(GameConfig.FIRE_SUPPLY_DURATION_MS);
            HeroAircraft.getInstance().restoreStraightShootIfCurrent(effectVersion);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Fire-power restore task interrupted.");
        }
    }
}
