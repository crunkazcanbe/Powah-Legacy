package com.pride.powah.tile;

import com.pride.powah.Tier;
import com.pride.powah.energy.Transfer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;

import javax.annotation.Nullable;

/** Energy Cell (creative = infinite source). Slots 0-1 charge items. */
public class TileEnergyCell extends TileEnergy {
    @Override protected int invSize() { return 2; }
    @Override public int slotLimit(int slot) { return 1; }
    @Override public boolean canInsert(int slot, ItemStack s) { return ChargeUtil.isChargeable(s); }

    public boolean isCreative() { return tier() == Tier.CREATIVE; }
    @Override public boolean keepEnergy() { return !isCreative(); }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();
        if (isCreative()) getEnergy().setStored(energyCapacity());
    }

    @Override
    protected int postTick() {
        if (isCreative()) getEnergy().setStored(getEnergy().getCapacity());
        return chargeItems(0, 2) + extractFromSides() > 0 ? 10 : -1;
    }

    @Override
    public long extractEnergy(long max, boolean sim, @Nullable EnumFacing side) {
        if (isCreative()) return canExtractEnergy(side) ? max : 0;
        return super.extractEnergy(max, sim, side);
    }

    @Override public boolean canExtractEnergy(@Nullable EnumFacing side) { return checkRedstone() && super.canExtractEnergy(side); }
    @Override public boolean canReceiveEnergy(@Nullable EnumFacing side) { return checkRedstone() && super.canReceiveEnergy(side); }
    @Override public Transfer transferType() { return isCreative() ? Transfer.EXTRACT : super.transferType(); }
}
