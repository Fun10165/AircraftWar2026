package edu.hitsz.aircraftwar2026.observer;

public interface SupplyEffectObserver {

    /**
     * @return score count contributed by destroyed objects. Non-scoring observers return 0.
     */
    int applyBombEffect();

    void applyFreezeEffect();
}
