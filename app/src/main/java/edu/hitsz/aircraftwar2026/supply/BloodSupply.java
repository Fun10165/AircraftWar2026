package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.config.GameConfig;

public class BloodSupply extends AbstractSupply {

    public BloodSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        HeroAircraft.getInstance().increaseHp(GameConfig.BLOOD_SUPPLY_RECOVER_HP);
    }

}
