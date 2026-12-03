package com.pride.powah.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;

import javax.annotation.Nullable;

/** One of the 35 outer reactor blocks: forwards items/fluids (and energy on the 5 extractor faces) to the core. */
public class TileReactorPart extends TilePowah {
    public BlockPos corePos = BlockPos.ORIGIN;
    public boolean built, extractor;

    @Override public boolean hasGui() { return false; }

    @Nullable
    public TileReactor core() {
        if (world == null || !world.isBlockLoaded(corePos)) return null;
        TileEntity te = world.getTileEntity(corePos);
        return te instanceof TileReactor ? (TileReactor) te : null;
    }

    @Override
    public void onRemoved() {
        TileReactor c = core();
        if (c != null && !world.isRemote) c.demolish(1); // this part is already air
    }

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing side) {
        TileReactor c = built ? core() : null;
        if (c == null) return false;
        if (cap == CapabilityEnergy.ENERGY) return extractor;
        return c.hasCapability(cap, null);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing side) {
        TileReactor c = built ? core() : null;
        if (c == null) return null;
        if (cap == CapabilityEnergy.ENERGY) return extractor ? c.getCapability(cap, null) : null;
        return c.getCapability(cap, null);
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        n.setBoolean("built", built);
        n.setBoolean("extractor", extractor);
        n.setTag("core_pos", NBTUtil.createPosTag(corePos));
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        boolean was = built;
        built = n.getBoolean("built");
        extractor = n.getBoolean("extractor");
        corePos = NBTUtil.getPosFromTag(n.getCompoundTag("core_pos"));
        if (world != null && world.isRemote && was != built) world.markBlockRangeForRenderUpdate(pos, pos);
    }
}
