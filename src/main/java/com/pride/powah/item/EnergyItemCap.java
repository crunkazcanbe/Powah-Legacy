package com.pride.powah.item;

import com.pride.powah.energy.Energy;
import com.pride.powah.tile.TilePowah;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nullable;

/** Forge Energy on an item; energy lives in the same tag the block reads when placed (PowahData/energy_stored_main_energy). */
public class EnergyItemCap implements ICapabilityProvider, IEnergyStorage {
    private final ItemStack stack;
    private final long capacity, maxIn, maxOut;
    private final boolean infinite;

    public EnergyItemCap(ItemStack stack, long capacity, long maxIn, long maxOut, boolean infinite) {
        this.stack = stack;
        this.capacity = capacity;
        this.maxIn = maxIn;
        this.maxOut = maxOut;
        this.infinite = infinite;
    }

    public static long get(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getCompoundTag(TilePowah.STACK_TAG).getLong("energy_stored_main_energy") : 0;
    }

    public static void set(ItemStack s, long v) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        NBTTagCompound t = s.getTagCompound();
        if (!t.hasKey(TilePowah.STACK_TAG)) t.setTag(TilePowah.STACK_TAG, new NBTTagCompound());
        t.getCompoundTag(TilePowah.STACK_TAG).setLong("energy_stored_main_energy", v);
    }

    private long stored() { return infinite ? capacity : Math.min(capacity, get(stack)); }

    public int receiveEnergy(int max, boolean sim) {
        if (infinite || stack.getCount() != 1) return 0;
        long r = Math.min(capacity - stored(), Math.min(maxIn, max));
        if (r <= 0) return 0;
        if (!sim) set(stack, stored() + r);
        return (int) r;
    }

    public int extractEnergy(int max, boolean sim) {
        if (stack.getCount() != 1 && !infinite) return 0;
        long r = Math.min(stored(), Math.min(maxOut, max));
        if (r <= 0) return 0;
        if (!sim && !infinite) set(stack, stored() - r);
        return (int) r;
    }

    public int getEnergyStored() { return Energy.clampInt(stored()); }
    public int getMaxEnergyStored() { return Energy.clampInt(capacity); }
    public boolean canExtract() { return maxOut > 0; }
    public boolean canReceive() { return maxIn > 0 && !infinite; }

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing f) { return cap == CapabilityEnergy.ENERGY; }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing f) {
        return cap == CapabilityEnergy.ENERGY ? CapabilityEnergy.ENERGY.cast(this) : null;
    }
}
