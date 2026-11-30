package edu.hitsz.aircraftwar2026.supply;

public class BombSupply extends EffectSupplySubject {

    private int destroyedScoreCount;

    public BombSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate() {
        destroyedScoreCount = notifyBombObservers();
        clearObservers();
        System.out.println("BombSupply active!");
    }

    public int getDestroyedScoreCount() {
        return destroyedScoreCount;
    }

}
