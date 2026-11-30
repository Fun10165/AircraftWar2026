package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;

public class FirePlusSupply extends AbstractSupply {

    public FirePlusSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        int effectVersion = HeroAircraft.getInstance().switchToRingShootForDuration();
        Thread restoreThread = new Thread(new FirePowerRestoreTask(effectVersion), "fire-plus-supply-restore");
        restoreThread.setDaemon(true);
        restoreThread.start();
        System.out.println("FirePlusSupply active!");
    }

}
