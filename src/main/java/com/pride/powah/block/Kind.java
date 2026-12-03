package com.pride.powah.block;

import com.pride.powah.PowahConfig;
import com.pride.powah.Tier;
import com.pride.powah.energy.Transfer;

/** Every Powah machine type. Facing: NONE, HORIZONTAL (faces the player), ALL (attaches to / points at the clicked block). */
public enum Kind {
    ENERGY_CELL("energy_cell", Facing.NONE, "energy_cells", true),
    ENDER_CELL("ender_cell", Facing.NONE, "ender_cells", true),
    ENDER_GATE("ender_gate", Facing.ALL, "ender_gates", false),
    ENERGY_CABLE("energy_cable", Facing.NONE, "cables", false),
    ENERGIZING_ROD("energizing_rod", Facing.ALL, "energizing_rods", true),
    FURNATOR("furnator", Facing.HORIZONTAL, "furnators", false),
    MAGMATOR("magmator", Facing.HORIZONTAL, "magmators", false),
    THERMO_GENERATOR("thermo_generator", Facing.NONE, "thermo_generators", false),
    SOLAR_PANEL("solar_panel", Facing.NONE, "solar_panels", true),
    REACTOR("reactor", Facing.NONE, "reactors", false),
    PLAYER_TRANSMITTER("player_transmitter", Facing.NONE, "player_transmitters", true),
    ENERGY_HOPPER("energy_hopper", Facing.ALL, "hoppers", true),
    ENERGY_DISCHARGER("energy_discharger", Facing.HORIZONTAL, "dischargers", false);

    public enum Facing { NONE, HORIZONTAL, ALL }

    public final String id;
    public final Facing facing;
    public final String cfg;
    public final boolean stack1;

    Kind(String id, Facing facing, String cfg, boolean stack1) {
        this.id = id;
        this.facing = facing;
        this.cfg = cfg;
        this.stack1 = stack1;
    }

    public boolean generator() {
        return this == FURNATOR || this == MAGMATOR || this == THERMO_GENERATOR || this == SOLAR_PANEL || this == REACTOR;
    }

    public boolean ender() {
        return this == ENDER_CELL || this == ENDER_GATE;
    }

    public boolean lit() {
        return this == MAGMATOR;
    }

    /** must sit on (and point at) a block with energy */
    public boolean attaches() {
        return this == ENERGIZING_ROD || this == ENDER_GATE;
    }

    public long capacity(Tier t) {
        switch (this) {
            case ENERGY_CABLE: case ENDER_CELL: case ENDER_GATE: return 0;
            default: return PowahConfig.get(cfg + ".capacity", t);
        }
    }

    public long transfer(Tier t) {
        return PowahConfig.get(cfg + ".transfer", t);
    }

    public long generation(Tier t) {
        return PowahConfig.get(cfg + ".generation", t);
    }

    public long charging(Tier t) {
        return PowahConfig.get(cfg + ".charging", t);
    }

    public Transfer transferType(Tier t) {
        if (generator() || this == ENERGY_DISCHARGER) return Transfer.EXTRACT;
        if (this == ENERGY_CELL && t == Tier.CREATIVE) return Transfer.EXTRACT;
        return Transfer.ALL;
    }

    public Tier[] tiers() {
        return this == ENERGY_CELL ? Tier.values() : Tier.NORMAL;
    }
}
