package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;

public class FireSupply extends AbstractSupply {

    public FireSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        int effectVersion = HeroAircraft.getInstance().switchToSpreadShootForDuration();
        if (effectVersion >= 0) {
            Thread restoreThread = new Thread(new FirePowerRestoreTask(effectVersion), "fire-supply-restore");
            restoreThread.setDaemon(true);
            restoreThread.start();
        }
        System.out.println("FireSupply active!");
    }

}
