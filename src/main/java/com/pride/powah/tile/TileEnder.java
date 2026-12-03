package com.pride.powah.tile;

import com.pride.powah.PowahConfig;
import com.pride.powah.block.BlockPowah;
import com.pride.powah.block.Kind;
import com.pride.powah.energy.Energy;
import com.pride.powah.item.IEnderExtender;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Ender Cell (slot 0 = extender, slots 1-2 charge) and Ender Gate (attached, energy only on its facing side).
 * Energy lives in {@link EnderNetwork} per owner + channel; the local copy is only for the client GUI.
 */
public class TileEnder extends TileEnergy {
    public int channel;
    public UUID owner;
    public String ownerName = "";
    private final Energy local = Energy.create(0);

    @Override protected int invSize() { return 3; }
    @Override public int slotLimit(int slot) { return 1; }

    public boolean isGate() { return kind() == Kind.ENDER_GATE; }
    public int maxChannels() { return PowahConfig.channels[Math.min(6, tier().ordinal())]; }

    @Override
    public Energy getEnergy() {
        if (world != null && !world.isRemote) return network();
        return local;
    }

    private Energy network() {
        return EnderNetwork.get(world).energy(owner, channel).setTransfer(energyTransfer());
    }

    @Override
    protected int postTick() {
        if (!world.isRemote && local.cloneFrom(network())) sync(5);
        long c = chargeItems(1, 3) + extractFromSides();
        if (c > 0 && !world.isRemote) EnderNetwork.get(world).markDirty();
        return c > 0 ? 10 : -1;
    }

    @Override
    public long insertEnergy(long max, boolean sim, @Nullable EnumFacing side) {
        long r = super.insertEnergy(max, sim, side);
        if (r > 0 && !sim) EnderNetwork.get(world).markDirty();
        return r;
    }

    @Override
    public long extractEnergy(long max, boolean sim, @Nullable EnumFacing side) {
        long r = super.extractEnergy(max, sim, side);
        if (r > 0 && !sim) EnderNetwork.get(world).markDirty();
        return r;
    }

    @Override public boolean canExtractEnergy(@Nullable EnumFacing side) { return owner != null && checkRedstone() && super.canExtractEnergy(side); }
    @Override public boolean canReceiveEnergy(@Nullable EnumFacing side) { return owner != null && checkRedstone() && super.canReceiveEnergy(side); }

    @Override
    public boolean isEnergyPresent(@Nullable EnumFacing side) {
        if (world != null && isGate()) return side != null && side == state().getValue(BlockPowah.FACING);
        return true;
    }

    @Override
    protected void onSlotChanged(int slot) {
        if (slot != 0 || isGate() || owner == null) return;
        ItemStack st = inv.getStackInSlot(0);
        if (st.getItem() instanceof IEnderExtender) {
            IEnderExtender e = (IEnderExtender) st.getItem();
            Energy en = network();
            long cap = e.extendedCapacity(st), newCap = en.getCapacity() + cap;
            if (cap > 0 && newCap > 0 && newCap <= Energy.MAX) {
                en.setCapacity(newCap);
                en.setStored(e.extendedEnergy(st) + en.getStored());
                EnderNetwork.get(world).markDirty();
                inv.setStackInSlot(0, ItemStack.EMPTY);
                world.playSound(null, pos, SoundEvents.ENTITY_ENDEREYE_DEATH, SoundCategory.BLOCKS, 1, 1);
            }
        }
    }

    @Override
    public boolean canInsert(int slot, ItemStack s) {
        if (slot == 0) {
            if (isGate() || !(s.getItem() instanceof IEnderExtender)) return false;
            long l = ((IEnderExtender) s.getItem()).extendedCapacity(s);
            return l > 0 && l + getEnergy().getCapacity() <= Energy.MAX;
        }
        return ChargeUtil.isChargeable(s);
    }

    public void setChannel(int c) {
        if (c >= 0 && c < maxChannels()) {
            channel = c;
            sync();
        }
    }

    @Override
    public void onPlaced(@Nullable EntityLivingBase placer, ItemStack stack) {
        super.onPlaced(placer, stack);
        if (owner == null && placer instanceof EntityPlayerMP && !(placer instanceof FakePlayer)) {
            owner = placer.getUniqueID();
            ownerName = placer.getName();
            sync();
        }
    }

    @Override
    public void writeStorable(NBTTagCompound n) {
        n.setInteger("channel", channel);
        if (owner != null) {
            n.setString("owner", owner.toString());
            n.setString("owner_name", ownerName);
        }
        super.writeStorable(n);
    }

    @Override
    public void readStorable(NBTTagCompound n) {
        super.readStorable(n);
        channel = n.getInteger("channel");
        if (n.hasKey("owner")) {
            owner = UUID.fromString(n.getString("owner"));
            ownerName = n.getString("owner_name");
        }
    }

    @Override
    public void writeSync(NBTTagCompound n) {
        local.write(n, "local", true, false);
        super.writeSync(n);
    }

    @Override
    public void readSync(NBTTagCompound n) {
        super.readSync(n);
        local.read(n, "local", true, false);
    }
}
