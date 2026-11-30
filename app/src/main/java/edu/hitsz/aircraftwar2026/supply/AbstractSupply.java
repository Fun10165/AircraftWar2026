package edu.hitsz.aircraftwar2026.supply;

import edu.hitsz.aircraftwar2026.basic.AbstractFlyingObject;

public abstract class AbstractSupply extends AbstractFlyingObject {

    protected int duration = 0;

    public AbstractSupply(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
        boundMode = BoundMode.BOTTOM_ONLY;
    }

    public abstract void activate();

}
