package com.pride.powah.tile;

import com.pride.powah.PowahConfig;
import com.pride.powah.block.BlockPowah;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

/** Energizing Rod: takes FE from the block it is attached to and beams it into the linked orb (20 tick warm-up). */
public class TileRod extends TileEnergy {
    public BlockPos orbPos;
    public final Ticker coolDown = new Ticker(20);

    @Override public boolean hasGui() { return false; }
    @Override protected boolean clientPostTick() { return true; }
    @Override public boolean keepEnergy() { return true; }

    @Override
    public boolean isEnergyPresent(@Nullable EnumFacing side) {
        return world != null && side != null && state().getBlock() instanceof BlockPowah && side == state().getValue(BlockPowah.FACING);
    }

    @Override
    protected int postTick() {
        boolean flag = false;
        TileOrb orb = orb();
        if (orb != null) {
            if (orb.containRecipe && getEnergy().hasEnergy()) {
                coolDown.onward();
                flag = true;
            } else if (coolDown.ticks > 0) {
                coolDown.back();
                flag = true;
            }
            if (coolDown.ended() && !world.isRemote) {
                long fill = Math.min(getEnergy().getStored(), energyTransfer());
                getEnergy().consume(orb.fillEnergy(fill));
                flag = true;
            }
        }
        return flag ? 10 : -1;
    }

    @Nullable
    public TileOrb orb() {
        if (world == null || orbPos == null || !world.isBlockLoaded(orbPos)) return null;
        TileEntity te = world.getTileEntity(orbPos);
        return te instanceof TileOrb ? (TileOrb) te : null;
    }

    public boolean hasOrb() {
        return orb() != null;
    }

    public void setOrbPos(@Nullable BlockPos p) {
        orbPos = p;
        sync(2);
    }

    public void findOrb() {
        if (world == null || world.isRemote) return;
        int r = PowahConfig.energizingRange;
        for (BlockPos p : BlockPos.getAllInBoxMutable(pos.add(-r, -r, -r), pos.add(r, r, r))) {
            if (world.getTileEntity(p) instanceof TileOrb) {
                setOrbPos(p.toImmutable());
                return;
            }
        }
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        if (orbPos != null) n.setTag("OrbPos", NBTUtil.createPosTag(orbPos));
        n.setDouble("cool", coolDown.ticks);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        orbPos = n.hasKey("OrbPos") ? NBTUtil.getPosFromTag(n.getCompoundTag("OrbPos")) : null;
        if (world == null || !world.isRemote) coolDown.ticks = n.getDouble("cool");
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos).grow(PowahConfig.energizingRange + 1);
    }
}
