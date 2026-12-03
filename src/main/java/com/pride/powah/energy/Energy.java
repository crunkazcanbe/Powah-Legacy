package com.pride.powah.energy;

import net.minecraft.nbt.NBTTagCompound;

/** Powah's long energy buffer (same semantics as owmii.powah.lib.logistics.energy.Energy, transactions -> simulate). */
public class Energy {
    public static final long MAX = 9_000_000_000_000_000_000L;
    private long capacity, stored, maxExtract, maxReceive;

    public Energy(long capacity, long transfer) {
        this.capacity = capacity;
        this.maxExtract = transfer;
        this.maxReceive = transfer;
    }

    public static Energy create(long capacity) {
        return new Energy(capacity, capacity);
    }

    public boolean cloneFrom(Energy o) {
        boolean f = false;
        if (capacity != o.capacity) { setCapacity(o.capacity); f = true; }
        if (stored != o.stored) { setStored(o.stored); f = true; }
        if (getTransfer() != o.getTransfer()) { setTransfer(o.getTransfer()); f = true; }
        return f;
    }

    public void read(NBTTagCompound nbt, String key, boolean cap, boolean transfer) {
        if (cap) capacity = nbt.getLong("energy_capacity_" + key);
        stored = nbt.getLong("energy_stored_" + key);
        if (transfer) {
            maxExtract = nbt.getLong("max_extract_" + key);
            maxReceive = nbt.getLong("max_receive_" + key);
        }
    }

    public void write(NBTTagCompound nbt, String key, boolean cap, boolean transfer) {
        if (cap) nbt.setLong("energy_capacity_" + key, capacity);
        nbt.setLong("energy_stored_" + key, stored);
        if (transfer) {
            nbt.setLong("max_extract_" + key, maxExtract);
            nbt.setLong("max_receive_" + key, maxReceive);
        }
    }

    public long insert(long max, boolean simulate) {
        if (!canReceive()) return 0;
        long r = Math.min(capacity - stored, Math.min(maxReceive, max));
        if (!simulate) stored += Math.max(0, r);
        return Math.max(0, r);
    }

    public long extract(long max, boolean simulate) {
        if (!canExtract()) return 0;
        long r = Math.min(stored, Math.min(maxExtract, max));
        if (!simulate) stored -= Math.max(0, r);
        return Math.max(0, r);
    }

    public long produce(long amount) {
        long m = Math.min(capacity - stored, Math.max(0, amount));
        stored += m;
        return m;
    }

    public long consume(long amount) {
        long m = Math.min(stored, Math.max(0, amount));
        stored -= m;
        return m;
    }

    public long getEmpty() { return capacity - getStored(); }
    public long getCapacity() { return capacity; }

    public Energy setCapacity(long c) {
        capacity = Math.max(0, Math.min(MAX, c));
        if (stored > capacity) stored = capacity;
        return this;
    }

    public long getStored() { return Math.min(stored, capacity); }

    public Energy setStored(long s) {
        stored = Math.max(0, Math.min(capacity, s));
        return this;
    }

    public long getMaxExtract() { return maxExtract; }
    public long getMaxReceive() { return maxReceive; }

    public Energy setTransfer(long t) {
        maxExtract = t;
        maxReceive = t;
        return this;
    }

    public long getTransfer() { return Math.max(maxExtract, maxReceive); }
    public boolean canExtract() { return maxExtract > 0 && !isEmpty(); }
    public boolean canReceive() { return maxReceive > 0 && !isFull(); }
    public float subSized() { return capacity > 0 ? (float) stored / capacity : 0; }
    public boolean hasEnergy() { return !isEmpty(); }
    public boolean isEmpty() { return stored <= 0; }
    public boolean isFull() { return stored > 0 && stored >= capacity; }
    public long getPercent() { return (long) (subSized() * 100); }
    public int toComparator() { return (int) (subSized() * 15); }

    public static int clampInt(long v) { return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, v)); }
}
