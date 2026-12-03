package com.pride.powah.tile;

import com.pride.powah.Tier;
import com.pride.powah.block.Kind;
import com.pride.powah.energy.Energy;
import com.pride.powah.energy.Transfer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.Arrays;

/** Port of PowahBaseEnergyStorageBlockEntity: long energy buffer, per-side transfer config, exposed as Forge Energy. */
public abstract class TileEnergy extends TilePowah {
    private final Energy energy = Energy.create(0);
    public final Transfer[] sides = new Transfer[6];
    private boolean sidesFromNbt;
    private final IEnergyStorage[] adapters = new IEnergyStorage[7];

    protected TileEnergy() {
        Arrays.fill(sides, Transfer.NONE);
    }

    public boolean keepEnergy() { return false; }

    public long energyCapacity() { return kind() == null ? 0 : kind().capacity(tier()); }
    public long energyTransfer() { return kind() == null ? 0 : kind().transfer(tier()); }
    public long energyGeneration() { return kind() == null ? 0 : kind().generation(tier()); }

    public Transfer transferType() {
        Kind k = kind();
        return k == null ? Transfer.ALL : k.transferType(tier());
    }

    public Energy getEnergy() { return energy; }

    public boolean isEnergyPresent(@Nullable EnumFacing side) { return true; }

    @Override
    protected void onFirstTick() {
        energy.setCapacity(energyCapacity());
        energy.setTransfer(energyTransfer());
        initSides();
        sync();
    }

    public void initSides() {
        if (!sidesFromNbt) for (EnumFacing f : EnumFacing.VALUES) setSide(f, transferType());
    }

    public Transfer side(@Nullable EnumFacing f) { return f == null ? Transfer.NONE : sides[f.getIndex()]; }

    public void setSide(@Nullable EnumFacing f, Transfer t) {
        if (f == null || transferType() == Transfer.NONE || !isEnergyPresent(f)) return;
        sides[f.getIndex()] = t;
    }

    public void nextSide(EnumFacing f) {
        setSide(f, side(f).next(transferType()));
        sidesFromNbt = true;
    }

    /** Powah SideConfig.nextTypeAll */
    public void nextSideAll() {
        boolean equal = true;
        int first = -1;
        for (int i = 1; i < 6; i++) {
            if (isEnergyPresent(EnumFacing.getFront(i))) {
                if (first < 0) first = sides[i].ordinal();
                else if (sides[i].ordinal() != first) equal = false;
            }
        }
        for (EnumFacing f : EnumFacing.VALUES) {
            if (equal) setSide(f, side(f).next(transferType()));
            else setSide(f, Transfer.ALL);
        }
        sidesFromNbt = true;
    }

    public boolean canExtractEnergy(@Nullable EnumFacing side) {
        return side == null || isEnergyPresent(side) && side(side).canExtract;
    }

    public boolean canReceiveEnergy(@Nullable EnumFacing side) {
        if (!transferType().canReceive) return false; // generators/dischargers never take energy (also not via reactor parts' null side)
        return side == null || isEnergyPresent(side) && side(side).canReceive;
    }

    public long extractEnergy(long max, boolean sim, @Nullable EnumFacing side) {
        if (!canExtractEnergy(side)) return 0;
        long r = getEnergy().extract(max, sim);
        if (r > 0 && !sim) sync(10);
        return r;
    }

    public long insertEnergy(long max, boolean sim, @Nullable EnumFacing side) {
        if (!canReceiveEnergy(side)) return 0;
        long r = getEnergy().insert(max, sim);
        if (r > 0 && !sim) sync(10);
        return r;
    }

    // ------------------------------------------------------------------ pushing / charging
    public static IEnergyStorage energyAt(IBlockAccess w, BlockPos pos, EnumFacing side) {
        TileEntity te = w.getTileEntity(pos);
        if (te != null && te.hasCapability(CapabilityEnergy.ENERGY, side)) return te.getCapability(CapabilityEnergy.ENERGY, side);
        return null;
    }

    public static boolean hasEnergyAt(IBlockAccess w, BlockPos pos, EnumFacing side) {
        return energyAt(w, pos, side) != null;
    }

    /** push into neighbours on sides that may extract */
    protected long extractFromSides() {
        long extracted = 0;
        if (world.isRemote) return 0;
        for (EnumFacing side : EnumFacing.VALUES) {
            long amount = Math.min(energyTransfer(), getEnergy().getStored());
            if (amount <= 0) return extracted;
            if (!canExtractEnergy(side)) continue;
            IEnergyStorage cap = energyAt(world, pos.offset(side), side.getOpposite());
            if (cap == null || !cap.canReceive()) continue;
            int accepted = cap.receiveEnergy(Energy.clampInt(amount), true);
            if (accepted > 0) {
                long ex = extractEnergy(accepted, false, side);
                cap.receiveEnergy(Energy.clampInt(ex), false);
                extracted += ex;
            }
        }
        return extracted;
    }

    protected long chargeItems(int from, int to) {
        long charged = ChargeUtil.chargeSlots(inv, from, to, energyTransfer(), getEnergy().getStored());
        getEnergy().consume(charged);
        return charged;
    }

    // ------------------------------------------------------------------ nbt
    @Override
    public void readSync(NBTTagCompound nbt) {
        if (nbt.hasKey("side_transfer_type")) {
            int[] a = nbt.getIntArray("side_transfer_type");
            for (int i = 0; i < a.length && i < 6; i++) sides[i] = Transfer.values()[Math.max(0, Math.min(3, a[i]))];
            sidesFromNbt = true;
        }
        if (!keepEnergy()) energy.read(nbt, "main_energy", true, false);
        super.readSync(nbt);
    }

    @Override
    public void writeSync(NBTTagCompound nbt) {
        int[] a = new int[6];
        for (int i = 0; i < 6; i++) a[i] = sides[i].ordinal();
        nbt.setIntArray("side_transfer_type", a);
        if (!keepEnergy()) energy.write(nbt, "main_energy", true, false);
        super.writeSync(nbt);
    }

    @Override
    public void writeStorable(NBTTagCompound nbt) {
        if (keepEnergy()) {
            getEnergy().write(nbt, "main_energy", false, false);
            nbt.setLong("energy_capacity_main_energy", getEnergy().getCapacity());
        }
        super.writeStorable(nbt);
    }

    @Override
    public void readStorable(NBTTagCompound nbt) {
        if (keepEnergy()) {
            long cap = Math.max(getEnergy().getCapacity(), nbt.getLong("energy_capacity_main_energy"));
            if (world != null) cap = Math.max(cap, energyCapacity()); // world is null while a chunk loads; onFirstTick sets the real value
            getEnergy().setCapacity(cap);
            getEnergy().setStored(nbt.getLong("energy_stored_main_energy"));
        }
        super.readStorable(nbt);
    }

    // ------------------------------------------------------------------ Forge Energy
    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing side) {
        if (cap == CapabilityEnergy.ENERGY) return isEnergyPresent(side);
        return super.hasCapability(cap, side);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing side) {
        if (cap == CapabilityEnergy.ENERGY) {
            if (!isEnergyPresent(side)) return null;
            int i = side == null ? 6 : side.getIndex();
            if (adapters[i] == null) adapters[i] = new Adapter(side);
            return CapabilityEnergy.ENERGY.cast(adapters[i]);
        }
        return super.getCapability(cap, side);
    }

    private final class Adapter implements IEnergyStorage {
        private final EnumFacing side;

        Adapter(@Nullable EnumFacing side) { this.side = side; }

        public int receiveEnergy(int max, boolean sim) { return Energy.clampInt(insertEnergy(max, sim, side)); }
        public int extractEnergy(int max, boolean sim) { return Energy.clampInt(TileEnergy.this.extractEnergy(max, sim, side)); }
        public int getEnergyStored() { return Energy.clampInt(getEnergy().getStored()); }
        public int getMaxEnergyStored() { return Energy.clampInt(getEnergy().getCapacity()); }
        public boolean canExtract() { return canExtractEnergy(side); }
        public boolean canReceive() { return canReceiveEnergy(side); }
    }

    public Tier tierOrStarter() { return tier(); }

    public IItemHandler items() { return inv; }

    public static boolean isChargeable(ItemStack s) { return ChargeUtil.isChargeable(s); }
}
