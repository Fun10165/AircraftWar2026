package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.observer.SupplyEffectObserver;

import java.util.ArrayList;
import java.util.List;

public abstract class EffectSupplySubject extends AbstractSupply {

    private final List<SupplyEffectObserver> observers = new ArrayList<>();

    public EffectSupplySubject(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    public void addObserver(SupplyEffectObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    public void clearObservers() {
        observers.clear();
    }

    protected int notifyBombObservers() {
        int destroyedScoreCount = 0;
        for (SupplyEffectObserver observer : observers) {
            destroyedScoreCount += observer.applyBombEffect();
        }
        return destroyedScoreCount;
    }

    protected void notifyFreezeObservers() {
        for (SupplyEffectObserver observer : observers) {
            observer.applyFreezeEffect();
        }
    }
}
