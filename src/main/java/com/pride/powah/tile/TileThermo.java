package com.pride.powah.tile;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

/** Thermo Generator: heat source block below + coolant fluid in the tank -> FE (Powah formula). */
public class TileThermo extends TileEnergy {
    public long generating;

    @Override protected int invSize() { return 1; }
    @Override protected int tankCapacity() { return 4000; }
    @Override protected boolean tankValid(FluidStack f) { return Generators.coolant(f) != null; }
    @Override public boolean keepEnergy() { return true; }
    @Override public boolean keepFluid() { return true; }
    @Override public int slotLimit(int slot) { return 1; }
    @Override public boolean canInsert(int slot, ItemStack s) { return ChargeUtil.isChargeable(s); }

    @Override
    protected int postTick() {
        boolean flag = chargeItems(0, 1) + extractFromSides() > 0;
        if (!world.isRemote && checkRedstone() && tank.getFluidAmount() > 0) {
            Integer cooling = Generators.coolant(tank.getFluid());
            if (cooling != null) {
                int heat = Generators.heat(world.getBlockState(pos.down()));
                if (!getEnergy().isFull() && heat != 0) {
                    double heatRatio = heat / 1000.0;
                    double coolantRatio = Math.max(1D, -cooling / 2D);
                    generating = (long) (heatRatio * coolantRatio * energyGeneration());
                    getEnergy().produce(generating);
                    if (world.getTotalWorldTime() % 40 == 0L) tank.drainInternal(1, true);
                } else generating = 0;
            } else generating = 0;
        } else if (!world.isRemote && tank.getFluidAmount() <= 0) generating = 0;
        return flag || generating > 0 ? 5 : -1;
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        n.setLong("generating", generating);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        generating = n.getLong("generating");
    }
}
