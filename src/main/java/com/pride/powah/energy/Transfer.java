package com.pride.powah.energy;

public enum Transfer {
    ALL(true, true), EXTRACT(true, false), RECEIVE(false, true), NONE(false, false);

    public final boolean canExtract, canReceive;

    Transfer(boolean e, boolean r) {
        canExtract = e;
        canReceive = r;
    }

    /** Powah: cycle through the modes the block allows (ALL -> all four, EXTRACT/RECEIVE -> that one + NONE). */
    public Transfer next(Transfer type) {
        if (type == ALL) return values()[(ordinal() + 1) % 4];
        if (type == EXTRACT) return this != NONE ? NONE : EXTRACT;
        if (type == RECEIVE) return this != NONE ? NONE : RECEIVE;
        return NONE;
    }

    public String key() {
        return "info.lollipop.io.mode." + name().toLowerCase();
    }
}
