package com.pride.powah.tile;

import com.pride.powah.EnergizingRecipes;
import com.pride.powah.PowahConfig;
import com.pride.powah.block.BlockOrb;
import com.pride.powah.energy.Energy;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Energizing Orb: slot 0 = output, slots 1-6 = inputs. Rods fill the buffer; when full the recipe completes. */
public class TileOrb extends TilePowah {
    public final Energy buffer = Energy.create(0);
    public boolean containRecipe;
    public String recipeId = "";
    private EnergizingRecipes.Recipe recipe;

    @Override protected int invSize() { return 7; }
    @Override public boolean hasGui() { return false; }
    @Override public int slotLimit(int slot) { return slot == 0 ? 64 : 1; }
    @Override public boolean canExtract(int slot, ItemStack s) { return slot == 0; }

    @Override
    public boolean canInsert(int slot, ItemStack s) {
        return slot != 0 && inv.getStackInSlot(0).isEmpty() && inv.getStackInSlot(slot).isEmpty();
    }

    public EnumFacing orbUp() {
        if (world != null && world.getBlockState(pos).getBlock() instanceof BlockOrb) return world.getBlockState(pos).getValue(BlockOrb.FACING).getOpposite();
        return EnumFacing.UP;
    }

    public Vec3d center() {
        EnumFacing up = orbUp();
        return new Vec3d(pos.getX() + 0.5 + up.getFrontOffsetX() * 0.1, pos.getY() + 0.5 + up.getFrontOffsetY() * 0.1, pos.getZ() + 0.5 + up.getFrontOffsetZ() * 0.1);
    }

    @Override
    protected void onFirstTick() {
        checkRecipe();
    }

    @Override
    protected void onSlotChanged(int slot) {
        buffer.setCapacity(0).setStored(0).setTransfer(0);
        checkRecipe();
    }

    private void checkRecipe() {
        if (world == null || world.isRemote) return;
        List<ItemStack> in = new ArrayList<>();
        for (int i = 1; i < 7; i++) in.add(inv.getStackInSlot(i));
        recipe = inv.getStackInSlot(0).isEmpty() ? EnergizingRecipes.find(in) : null;
        if (recipe != null) {
            buffer.setCapacity(recipe.scaledEnergy());
            buffer.setTransfer(recipe.scaledEnergy());
            recipeId = recipe.id;
        } else {
            buffer.setCapacity(0).setStored(0).setTransfer(0);
            recipeId = "";
        }
        containRecipe = recipe != null;
        sync(1);
    }

    public long fillEnergy(long amount) {
        long filled = Math.min(buffer.getEmpty(), amount);
        if (recipe != null && filled > 0) {
            buffer.produce(filled);
            if (buffer.isFull()) {
                ItemStack out = recipe.result.copy();
                for (int i = 0; i < 7; i++) inv.setStackInSlot(i, ItemStack.EMPTY);
                inv.setStackInSlot(0, out);
                buffer.setCapacity(0).setStored(0).setTransfer(0);
                markDirty();
            }
            sync(5);
        }
        return filled;
    }

    /** Powah EnergizingOrbBlock.useItemOn: empty hand or finished output -> take; item in hand -> add one */
    public boolean activate(EntityPlayer p, EnumHand hand) {
        ItemStack held = p.getHeldItem(hand);
        ItemStack out = inv.getStackInSlot(0);
        if (held.isEmpty() || !out.isEmpty()) {
            if (!world.isRemote) {
                for (int i = 0; i < 7; i++) {
                    ItemStack s = inv.getStackInSlot(i);
                    if (!s.isEmpty()) {
                        inv.setStackInSlot(i, ItemStack.EMPTY);
                        if (!p.inventory.addItemStackToInventory(s)) p.dropItem(s, false);
                        break;
                    }
                }
            }
            return true;
        }
        for (int i = 1; i < 7; i++) {
            if (inv.getStackInSlot(i).isEmpty()) {
                if (!world.isRemote) {
                    ItemStack one = held.copy();
                    one.setCount(1);
                    inv.setStackInSlot(i, one);
                    if (!p.capabilities.isCreativeMode) held.shrink(1);
                }
                return true;
            }
        }
        return true;
    }

    public int nonEmpty() {
        return inv.count(s -> true);
    }

    /** link every rod in range that has no orb yet */
    public void search() {
        if (world == null || world.isRemote) return;
        int r = PowahConfig.energizingRange;
        for (BlockPos p : BlockPos.getAllInBoxMutable(pos.add(-r, -r, -r), pos.add(r, r, r))) {
            if (!world.isBlockLoaded(p)) continue;
            TileEntity te = world.getTileEntity(p);
            if (te instanceof TileRod && !((TileRod) te).hasOrb()) ((TileRod) te).setOrbPos(pos.toImmutable());
        }
    }

    @Override
    public void onRemoved() {
        super.onRemoved();
        if (world == null || world.isRemote) return;
        int r = PowahConfig.energizingRange;
        for (BlockPos p : BlockPos.getAllInBoxMutable(pos.add(-r, -r, -r), pos.add(r, r, r))) {
            TileEntity te = world.getTileEntity(p);
            if (te instanceof TileRod && pos.equals(((TileRod) te).orbPos)) ((TileRod) te).setOrbPos(null);
        }
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        buffer.write(n, "buffer", true, false);
        n.setBoolean("contain_recipe", containRecipe);
        n.setString("recipe", recipeId);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        buffer.read(n, "buffer", true, false);
        buffer.setTransfer(buffer.getCapacity());
        containRecipe = n.getBoolean("contain_recipe");
        recipeId = n.getString("recipe");
    }

    @Override
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        return new net.minecraft.util.math.AxisAlignedBB(pos).grow(1);
    }
}
