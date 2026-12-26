package net.axelwf.dinomod.herd;

import java.util.List;

/** Whom an order is for. Each has a key and a wheel of its own. */
public enum Audience {
    HERD(HerdOrder.ATTACK, HerdOrder.AGGRESSIVE, HerdOrder.DEFENSIVE, HerdOrder.PASSIVE, HerdOrder.STAY, HerdOrder.HOME, HerdOrder.MEMBER, HerdOrder.FOLLOW),
    /** All others nearby, see {@link Everyone}. */
    EVERYONE(HerdOrder.ATTACK, HerdOrder.WANDER, HerdOrder.STAY, HerdOrder.FOLLOW);

    private final List<HerdOrder> orders;

    Audience(HerdOrder... orders) {
        this.orders = List.of(orders);
    }

    /** What it can be told, in the order of the wheel: clockwise from the top. */
    public List<HerdOrder> orders() {
        return orders;
    }
}
