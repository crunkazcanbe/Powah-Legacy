package com.pride.powah.tile;

import com.pride.powah.PowahConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;

/** Furnator: solid furnace fuel -> FE (energy_per_fuel_tick per burn tick). Slot 0 charge, slot 1 fuel. */
public class TileFurnator extends TileEnergy {
    public final Ticker carbon = new Ticker(0);
    public boolean burning;

    @Override protected int invSize() { return 2; }
    @Override public boolean keepEnergy() { return true; }

    @Override
    protected int postTick() {
        if (!world.isRemote && checkRedstone()) {
            boolean flag = false;
            if (carbon.isEmpty()) {
                ItemStack st = inv.getStackInSlot(1);
                int burn = st.isEmpty() ? 0 : TileEntityFurnace.getItemBurnTime(st);
                if (burn > 0) {
                    carbon.setAll(burn * (double) PowahConfig.energyPerFuelTick);
                    ItemStack cont = st.getItem().getContainerItem(st);
                    if (!cont.isEmpty() && st.getCount() == 1) inv.setStackInSlot(1, cont);
                    else inv.extractItem(1, 1, false);
                    sync(4);
                }
            }
            if (!carbon.isEmpty() && !getEnergy().isFull()) {
                long produce = Math.min(getEnergy().getEmpty(), Math.min(energyGeneration(), (long) carbon.ticks));
                getEnergy().produce(produce);
                carbon.back(produce);
                if (carbon.isEmpty()) carbon.setAll(0);
                flag = true;
                sync(4);
            }
            if (burning != flag) {
                burning = flag;
                sync(4);
            }
        }
        return chargeItems(0, 1) + extractFromSides() > 0 ? 10 : -1;
    }

    @Override
    public boolean canInsert(int slot, ItemStack s) {
        return slot == 1 && TileEntityFurnace.getItemBurnTime(s) > 0 || slot == 0 && ChargeUtil.isChargeable(s);
    }

    @Override
    public void writeStorable(NBTTagCompound n) {
        carbon.write(n, "carbon");
        super.writeStorable(n);
    }

    @Override
    public void readStorable(NBTTagCompound n) {
        super.readStorable(n);
        carbon.read(n, "carbon");
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        n.setBoolean("burning", burning);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        burning = n.getBoolean("burning");
    }
}
