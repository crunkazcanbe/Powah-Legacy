package com.pride.powah.tile;

import com.pride.powah.block.BlockPowah;
import com.pride.powah.energy.Energy;
import com.pride.powah.energy.Transfer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Energy cable (port of CableBlockEntity + CableNet): energy inserted into any cable is pushed straight into the
 * machines touching any cable of the same network (same block = same tier), round-robin, no buffer.
 */
public class TileCable extends TileEnergy {
    public final EnumSet<EnumFacing> energySides = EnumSet.noneOf(EnumFacing.class);
    private Net net;
    private int startIndex;

    static final class Net {
        final List<TileCable> cables;
        boolean inserting;

        Net(List<TileCable> c) { cables = c; }
    }

    @Override public boolean hasGui() { return true; }

    public static boolean canConnectEnergy(IBlockAccess w, BlockPos pos, EnumFacing f) {
        TileEntity te = w.getTileEntity(pos.offset(f));
        return !(te instanceof TileCable) && te != null && TileEnergy.hasEnergyAt(w, pos.offset(f), f.getOpposite());
    }

    /** Powah CableBlock.getHitSide */
    @Nullable
    public static EnumFacing hitSide(float x, float y, float z) {
        if (x > 0 && x < 0.4) return EnumFacing.WEST;
        if (x > 0.6 && x < 1) return EnumFacing.EAST;
        if (z > 0 && z < 0.4) return EnumFacing.NORTH;
        if (z > 0.6 && z < 1) return EnumFacing.SOUTH;
        if (y > 0.6 && y < 1) return EnumFacing.UP;
        if (y > 0 && y < 0.4) return EnumFacing.DOWN;
        return null;
    }

    public void updateSides() {
        if (world == null || world.isRemote) return;
        EnumSet<EnumFacing> old = EnumSet.copyOf(energySides);
        energySides.clear();
        for (EnumFacing f : EnumFacing.VALUES) if (canConnectEnergy(world, pos, f)) energySides.add(f);
        if (!old.equals(energySides)) sync();
        invalidateAround();
    }

    // ------------------------------------------------------------------ network
    private void invalidateAround() {
        if (net != null) for (TileCable c : net.cables) c.net = null;
        for (EnumFacing f : EnumFacing.VALUES) {
            TileEntity te = world.getTileEntity(pos.offset(f));
            if (te instanceof TileCable && ((TileCable) te).net != null && sameNet((TileCable) te))
                for (TileCable c : ((TileCable) te).net.cables) c.net = null;
        }
    }

    private boolean sameNet(TileCable o) {
        return o.getBlockType() == getBlockType();
    }

    private List<TileCable> cables() {
        if (net == null) {
            LinkedHashSet<TileCable> set = new LinkedHashSet<>();
            ArrayDeque<TileCable> q = new ArrayDeque<>();
            set.add(this);
            q.add(this);
            while (!q.isEmpty()) {
                TileCable cur = q.pop();
                for (EnumFacing f : EnumFacing.VALUES) {
                    BlockPos p = cur.pos.offset(f);
                    if (!world.isBlockLoaded(p)) continue;
                    TileEntity te = world.getTileEntity(p);
                    if (te instanceof TileCable && !te.isInvalid() && sameNet((TileCable) te) && set.add((TileCable) te)) q.add((TileCable) te);
                }
            }
            Net n = new Net(new ArrayList<>(set));
            for (TileCable c : n.cables) c.net = n;
        }
        return net.cables;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (world != null && !world.isRemote) invalidateAround();
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (net != null) for (TileCable c : net.cables) c.net = null;
    }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();
        updateSides();
    }

    @Override
    protected int postTick() {
        if (!world.isRemote && ticks % 40 == 7) updateSides(); // catch neighbours that gained/lost energy capability
        return -1;
    }

    @Override public boolean keepEnergy() { return false; }

    @Override
    public long insertEnergy(long max, boolean sim, @Nullable EnumFacing dir) {
        if (world == null || world.isRemote || dir == null || !checkRedstone() || !canReceiveEnergy(dir)) return 0;
        List<TileCable> list = cables();
        Net n = net;
        if (n == null || n.inserting) return 0;
        n.inserting = true;
        long received = 0;
        try {
            int size = list.size();
            int start = startIndex % size;
            if (!sim) startIndex++;
            for (int k = 0; k < size; k++) {
                TileCable c = list.get((start + k) % size);
                long amount = max - received;
                if (amount <= 0) break;
                if (!c.energySides.isEmpty() && !c.isInvalid()) received += c.push(amount, sim, dir, this);
            }
        } finally {
            n.inserting = false;
        }
        return received;
    }

    private long push(long max, boolean sim, EnumFacing dir, TileCable from) {
        long received = 0;
        int shift = (int) (world.getTotalWorldTime() % 6);
        for (int i = 0; i < 6; i++) {
            EnumFacing side = EnumFacing.getFront((i + shift) % 6);
            if (!energySides.contains(side)) continue;
            long amount = Math.min(max - received, energyTransfer());
            if (amount <= 0) break;
            if (from == this && side == dir || !canExtractEnergy(side)) continue;
            BlockPos p = pos.offset(side);
            if (from.pos.offset(dir).equals(p)) continue;
            IEnergyStorage e = energyAt(world, p, side.getOpposite());
            if (e != null && e.canReceive()) received += e.receiveEnergy(Energy.clampInt(amount), sim);
        }
        return received;
    }

    @Override
    public long extractEnergy(long max, boolean sim, @Nullable EnumFacing side) {
        return 0;
    }

    @Override
    public boolean canExtractEnergy(@Nullable EnumFacing side) {
        return side != null && side(side).canExtract;
    }

    @Override
    public boolean canReceiveEnergy(@Nullable EnumFacing side) {
        return side != null && side(side).canReceive;
    }

    /** for the TESR: show a plate where a machine is attached and the side is not OFF */
    public Transfer plate(EnumFacing f) {
        Transfer t = side(f);
        return energySides.contains(f) && (t.canExtract || t.canReceive) ? t : Transfer.NONE;
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        byte b = 0;
        for (EnumFacing f : energySides) b |= 1 << f.getIndex();
        n.setByte("cs", b);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        byte b = n.getByte("cs");
        energySides.clear();
        for (EnumFacing f : EnumFacing.VALUES) if ((b & (1 << f.getIndex())) != 0) energySides.add(f);
        if (world != null && world.isRemote) {
            net.minecraft.block.state.IBlockState s = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, s, s, 8); // re-render connections
        }
    }

    public static boolean isCable(World w, BlockPos p) {
        return w.getBlockState(p).getBlock() instanceof BlockPowah && w.getTileEntity(p) instanceof TileCable;
    }
}
