package com.pride.powah.item;

import com.pride.powah.PowahConfig;
import com.pride.powah.Tier;
import com.pride.powah.tile.ChargeUtil;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Battery: portable FE. Shift + right click = charge the rest of your inventory (glows while on). */
public class ItemBattery extends Item implements IEnderExtender {
    public final Tier tier;

    public ItemBattery(Tier tier) {
        this.tier = tier;
        setMaxStackSize(1);
    }

    public long capacity() { return PowahConfig.get("batteries.capacity", tier); }
    public long transfer() { return PowahConfig.get("batteries.capacity", tier); } // Powah: battery transfer = capacity

    @Nullable
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt) {
        return new EnergyItemCap(stack, capacity(), transfer(), transfer(), false);
    }

    static boolean charging(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().getBoolean("charging");
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        if (p.isSneaking()) {
            if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
            s.getTagCompound().setBoolean("charging", !charging(s));
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }
        return super.onItemRightClick(w, p, hand);
    }

    @Override
    public void onUpdate(ItemStack s, World w, Entity e, int slot, boolean selected) {
        if (w.isRemote || !(e instanceof EntityPlayer) || !charging(s)) return;
        IEnergyStorage st = ChargeUtil.cap(s);
        if (st == null) return;
        long charged = ChargeUtil.chargePlayer((EntityPlayer) e, transfer(), st.getEnergyStored(), x -> !(x.getItem() instanceof ItemBattery));
        st.extractEnergy((int) charged, false);
    }

    @Override public boolean hasEffect(ItemStack s) { return charging(s); }
    @Override public boolean showDurabilityBar(ItemStack s) { return EnergyItemCap.get(s) < capacity(); }
    @Override public double getDurabilityForDisplay(ItemStack s) { return 1 - (double) EnergyItemCap.get(s) / capacity(); }
    @Override public int getRGBDurabilityForDisplay(ItemStack s) { return 0xE52626; }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack o, ItemStack n, boolean changed) {
        return changed || o.getItem() != n.getItem();
    }

    @Override public long extendedCapacity(ItemStack s) { return capacity(); }
    @Override public long extendedEnergy(ItemStack s) { return EnergyItemCap.get(s); }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        Fmt.line(l, "info.lollipop.stored", "info.lollipop.fe.stored", Fmt.commas(EnergyItemCap.get(s)), Fmt.num(capacity()));
        Fmt.line(l, "info.lollipop.max.io", "info.lollipop.fe.pet.tick", Fmt.num(transfer()));
    }
}
