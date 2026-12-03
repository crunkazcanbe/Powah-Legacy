package com.pride.powah.tile;

import com.pride.powah.Content;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;

import javax.annotation.Nullable;

/** Solar Panel: sky + day; a Lens of Ender makes it work without sky. Energy only from the bottom. */
public class TileSolar extends TileEnergy {
    public boolean canSeeSky, hasLensOfEnder;

    @Override protected int invSize() { return 1; }
    @Override public boolean keepEnergy() { return true; }
    @Override public int slotLimit(int slot) { return 1; }
    @Override public boolean canInsert(int slot, ItemStack s) { return ChargeUtil.isChargeable(s); }
    @Override public boolean isEnergyPresent(@Nullable EnumFacing side) { return side == EnumFacing.DOWN; }

    @Override
    protected int postTick() {
        if (world.isRemote) return -1;
        boolean flag = chargeItems(0, 1) + extractFromSides() > 0;
        if (checkRedstone()) {
            if (!hasLensOfEnder && ticks % 40 == 0) {
                boolean now = world.canSeeSky(pos.up());
                if (now != canSeeSky) { canSeeSky = now; sync(); }
            }
            if (!getEnergy().isFull() && (canSeeSky || hasLensOfEnder) && world.provider.hasSkyLight() && world.getSkylightSubtracted() < 4) {
                getEnergy().produce(energyGeneration());
                flag = true;
            }
        }
        return flag ? 5 : -1;
    }

    public void setLens(boolean v) {
        hasLensOfEnder = v;
        sync();
    }

    @Override
    public void onRemoved() {
        super.onRemoved();
        if (hasLensOfEnder && !world.isRemote)
            InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Content.LENS_OF_ENDER));
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        n.setBoolean("can_see_sky", canSeeSky);
        n.setBoolean("has_lens_of_ender", hasLensOfEnder);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        canSeeSky = n.getBoolean("can_see_sky");
        hasLensOfEnder = n.getBoolean("has_lens_of_ender");
    }
}
