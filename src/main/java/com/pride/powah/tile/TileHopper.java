package com.pride.powah.tile;

import com.pride.powah.block.BlockPowah;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

/** Energy Hopper: charges the items inside the container it points at. */
public class TileHopper extends TileEnergy {
    @Override public boolean keepEnergy() { return true; }

    @Override
    protected int postTick() {
        long ex = 0;
        if (!world.isRemote && checkRedstone()) {
            EnumFacing f = state().getValue(BlockPowah.FACING);
            TileEntity te = world.getTileEntity(pos.offset(f));
            long rate = kind().charging(tier());
            if (te instanceof IInventory) ex = ChargeUtil.chargeInventory((IInventory) te, rate, getEnergy().getStored());
            else if (te != null && te.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, f.getOpposite())) {
                IItemHandler h = te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, f.getOpposite());
                ex = ChargeUtil.chargeSlots(h, 0, h.getSlots(), rate, getEnergy().getStored());
                if (ex > 0) te.markDirty();
            }
            getEnergy().consume(ex);
        }
        return ex > 0 ? 5 : -1;
    }
}
