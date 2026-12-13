package com.tamam.app.data.model;

public class Adherence {

    private final int taken;
    private final int missed;

    public Adherence(int taken, int missed) {
        this.taken = taken;
        this.missed = missed;
    }

    public int getTaken() {
        return taken;
    }

    public int getTotal() {
        return taken + missed;
    }

    public int getPercent() {
        if (getTotal() == 0) {
            return 0;
        }
        return Math.round(taken * 100f / getTotal());
    }
}
