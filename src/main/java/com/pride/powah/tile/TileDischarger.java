package com.pride.powah.tile;

import net.minecraft.item.ItemStack;

/** Energy Discharger: drains FE items in its 7 slots, pushes it out. */
public class TileDischarger extends TileEnergy {
    @Override protected int invSize() { return 7; }
    @Override public boolean keepEnergy() { return true; }
    @Override public int slotLimit(int slot) { return 1; }
    @Override public boolean canInsert(int slot, ItemStack s) { return ChargeUtil.isChargeable(s); }

    @Override
    protected int postTick() {
        long ex = 0;
        if (!world.isRemote) {
            if (checkRedstone()) {
                ex = ChargeUtil.dischargeSlots(inv, energyTransfer(), energyCapacity() - getEnergy().getStored());
                getEnergy().produce(ex);
            }
            ex += extractFromSides();
        }
        return ex > 0 ? 5 : -1;
    }
}
