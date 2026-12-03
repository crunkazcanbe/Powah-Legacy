package com.pride.powah.tile;

import com.pride.powah.block.BlockPowah;
import com.pride.powah.energy.Energy;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

/** Magmator: hot fluid (lava 10000 FE per bucket, drained 100 mB at a time) -> FE. */
public class TileMagmator extends TileEnergy {
    public final Energy buffer = Energy.create(0);
    public boolean burning;
    private int burningTicks;

    @Override protected int invSize() { return 1; }
    @Override protected int tankCapacity() { return 4000; }
    @Override protected boolean tankValid(FluidStack f) { return Generators.magmatic(f) != 0; }
    @Override public boolean keepEnergy() { return true; }
    @Override public boolean keepFluid() { return true; }
    @Override public int slotLimit(int slot) { return 1; }
    @Override public boolean canInsert(int slot, ItemStack s) { return ChargeUtil.isChargeable(s); }

    @Override
    protected int postTick() {
        if (!world.isRemote) {
            if (checkRedstone()) {
                if (buffer.isEmpty() && tank.getFluidAmount() > 0) {
                    int per = Generators.magmatic(tank.getFluid());
                    if (per > 0) {
                        int drain = Math.min(tank.getFluidAmount(), 100);
                        long e = (long) drain * per / 100; // Powah: energyProduced per 100 mB
                        buffer.setCapacity(e);
                        buffer.setStored(e);
                        tank.drainInternal(drain, true);
                    }
                }
                long min = Math.min(energyGeneration(), buffer.getStored());
                if (min > 0 && getEnergy().getEmpty() >= min) {
                    getEnergy().produce(min);
                    buffer.consume(min);
                    burningTicks = 5;
                    sync(4);
                }
            }
            boolean visibly = burningTicks-- > 0;
            if (burning != visibly) {
                burning = visibly;
                IBlockState s = state();
                if (s.getBlock() instanceof BlockPowah) world.setBlockState(pos, s.withProperty(BlockPowah.LIT, visibly), 3);
                sync(4);
            }
        }
        return chargeItems(0, 1) + extractFromSides() > 0 ? 10 : -1;
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        buffer.write(n, "energy_buffer", true, false);
        n.setBoolean("burning", burning);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        buffer.read(n, "energy_buffer", true, false);
        burning = n.getBoolean("burning");
    }
}
