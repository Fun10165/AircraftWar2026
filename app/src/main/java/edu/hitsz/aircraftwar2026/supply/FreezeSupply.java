package edu.hitsz.aircraftwar2026.supply;

public class FreezeSupply extends EffectSupplySubject {

    public FreezeSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        notifyFreezeObservers();
        clearObservers();
        System.out.println("FreezeSupply active!");
    }

}
