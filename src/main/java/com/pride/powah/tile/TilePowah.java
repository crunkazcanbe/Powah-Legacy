package com.pride.powah.tile;

import com.pride.powah.Tier;
import com.pride.powah.block.BlockPowah;
import com.pride.powah.block.Kind;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * Port of Powah's PowahBaseBlockEntity + PowahBaseTickingBlockEntity: inventory, optional tank, redstone mode, delayed sync.
 * NBT: "storable" data (energy/fluid/owner/channel...) goes into the dropped item; inventory is dropped.
 */
public abstract class TilePowah extends TileEntity implements ITickable {
    public static final String STACK_TAG = "PowahData";
    public final Inv inv = new Inv(invSize());
    public final FluidTank tank;
    public int redstone; // 0 ignore, 1 on (needs signal), 2 off (needs no signal)
    public int ticks;
    private int syncTicks = -1;
    public boolean containerOpen;

    protected TilePowah() {
        int cap = tankCapacity();
        tank = cap > 0 ? new FluidTank(cap) {
            @Override
            public boolean canFillFluidType(FluidStack f) {
                return f != null && tankValid(f);
            }

            @Override
            protected void onContentsChanged() {
                sync(10);
            }
        } : null;
        if (tank != null) tank.setTileEntity(this);
    }

    protected int invSize() { return 0; }
    protected int tankCapacity() { return 0; }
    protected boolean tankValid(FluidStack f) { return true; }
    public int slotLimit(int slot) { return 64; }
    public boolean canInsert(int slot, ItemStack s) { return true; }
    public boolean canExtract(int slot, ItemStack s) { return true; }
    protected void onSlotChanged(int slot) {}
    public boolean keepFluid() { return false; }
    public boolean hasGui() { return true; }

    public Kind kind() {
        Block b = getBlockType();
        return b instanceof BlockPowah ? ((BlockPowah) b).kind : null;
    }

    public Tier tier() {
        Block b = world == null ? null : world.getBlockState(pos).getBlock();
        return b instanceof BlockPowah ? ((BlockPowah) b).tier : Tier.STARTER;
    }

    public IBlockState state() {
        return world.getBlockState(pos);
    }

    // ------------------------------------------------------------------ tick
    @Override
    public void update() {
        if (world == null) return;
        if (ticks == 0) onFirstTick();
        int i = !world.isRemote || clientPostTick() ? postTick() : -1;
        if (i > -1 && !world.isRemote) sync(i);
        ticks++;
        if (!world.isRemote) {
            if (syncTicks > -1) syncTicks--;
            if (syncTicks == 0) sync();
        } else clientTick();
    }

    protected void onFirstTick() {}
    protected int postTick() { return -1; }
    protected boolean clientPostTick() { return false; }
    protected void clientTick() {}

    public void sync(int delay) {
        if (world != null && !world.isRemote && (syncTicks <= 0 || delay < syncTicks)) syncTicks = delay;
    }

    public void sync() {
        if (world == null || world.isRemote) return;
        markDirty();
        IBlockState s = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, s, s, 2);
    }

    public boolean checkRedstone() {
        if (redstone == 0) return true;
        boolean power = world.isBlockPowered(pos);
        return power && redstone == 1 || !power && redstone == 2;
    }

    // ------------------------------------------------------------------ nbt
    /** data that stays in the item when the block is broken */
    public void writeStorable(NBTTagCompound nbt) {
        if (tank != null && keepFluid()) nbt.setTag("tank", tank.writeToNBT(new NBTTagCompound()));
    }

    public void readStorable(NBTTagCompound nbt) {
        if (tank != null && keepFluid() && nbt.hasKey("tank")) tank.readFromNBT(nbt.getCompoundTag("tank"));
    }

    public void writeSync(NBTTagCompound nbt) {
        nbt.setTag("inv", inv.serializeNBT());
        if (tank != null && !keepFluid()) nbt.setTag("tank", tank.writeToNBT(new NBTTagCompound()));
        nbt.setInteger("redstone_mode", redstone);
        writeStorable(nbt);
    }

    public void readSync(NBTTagCompound nbt) {
        if (nbt.hasKey("inv")) {
            NBTTagCompound t = nbt.getCompoundTag("inv");
            t.setInteger("Size", inv.getSlots());
            inv.deserializeNBT(t);
        }
        if (tank != null && !keepFluid()) {
            if (nbt.hasKey("tank")) tank.readFromNBT(nbt.getCompoundTag("tank"));
            else tank.setFluid(null);
        }
        redstone = nbt.getInteger("redstone_mode");
        readStorable(nbt);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        writeSync(nbt);
        return nbt;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        readSync(nbt);
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        readFromNBT(tag);
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readSync(pkt.getNbtCompound());
    }

    @Override
    public boolean shouldRefresh(World w, BlockPos p, IBlockState o, IBlockState n) {
        return o.getBlock() != n.getBlock();
    }

    public void onPlaced(@Nullable EntityLivingBase placer, ItemStack stack) {
        if (stack.hasTagCompound() && stack.getTagCompound().hasKey(STACK_TAG)) {
            readStorable(stack.getTagCompound().getCompoundTag(STACK_TAG));
            sync();
        }
    }

    public ItemStack storeToStack(ItemStack stack) {
        NBTTagCompound t = new NBTTagCompound();
        writeStorable(t);
        if (!t.hasNoTags()) {
            if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
            stack.getTagCompound().setTag(STACK_TAG, t);
        }
        return stack;
    }

    /** block is being removed: drop the inventory */
    public void onRemoved() {
        if (world == null || world.isRemote) return;
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (!s.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), s);
            inv.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    // ------------------------------------------------------------------ capabilities
    private final IItemHandler automation = new IItemHandler() {
        public int getSlots() { return inv.getSlots(); }
        public ItemStack getStackInSlot(int s) { return inv.getStackInSlot(s); }
        public ItemStack insertItem(int s, ItemStack st, boolean sim) { return canInsert(s, st) ? inv.insertItem(s, st, sim) : st; }
        public ItemStack extractItem(int s, int a, boolean sim) {
            return canExtract(s, inv.getStackInSlot(s)) ? inv.extractItem(s, a, sim) : ItemStack.EMPTY;
        }
        public int getSlotLimit(int s) { return inv.getSlotLimit(s); }
    };

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing side) {
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && inv.getSlots() > 0) return true;
        if (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && tank != null) return true;
        return super.hasCapability(cap, side);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing side) {
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && inv.getSlots() > 0)
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(side == null ? inv : automation);
        if (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && tank != null) return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(tank);
        return super.getCapability(cap, side);
    }

    /** the real inventory (GUI slots use it; automation goes through {@link #automation}) */
    public class Inv extends ItemStackHandler {
        Inv(int size) { super(size); }

        @Override
        public int getSlotLimit(int slot) { return slotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return canInsert(slot, stack); }

        @Override
        protected void onContentsChanged(int slot) {
            markDirty();
            if (world != null && !world.isRemote) {
                onSlotChanged(slot);
                sync(2);
            }
        }

        public int count(Predicate<ItemStack> p) {
            int c = 0;
            for (ItemStack s : stacks) if (!s.isEmpty() && p.test(s)) c++;
            return c;
        }
    }
}
