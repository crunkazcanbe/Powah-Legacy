package com.pride.powah.item;

import com.pride.powah.Tier;
import com.pride.powah.block.BlockPowah;
import com.pride.powah.block.Kind;
import com.pride.powah.energy.Transfer;
import com.pride.powah.PowahConfig;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Item form of every machine: keeps energy (FE item capability), cells extend Ender networks, reactor needs 36 blocks. */
public class ItemBlockPowah extends ItemBlock implements IEnderExtender {
    public final BlockPowah b;

    public ItemBlockPowah(BlockPowah b) {
        super(b);
        this.b = b;
        if (b.kind.stack1) setMaxStackSize(1);
        setRegistryName(b.getRegistryName());
    }

    private boolean hasItemEnergy() {
        Kind k = b.kind;
        return k != Kind.ENERGY_CABLE && k != Kind.ENDER_CELL && k != Kind.ENDER_GATE && k != Kind.REACTOR && b.kind.capacity(b.tier) > 0;
    }

    @Nullable
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt) {
        if (!hasItemEnergy()) return null;
        Transfer t = b.kind.transferType(b.tier);
        long tr = b.kind.transfer(b.tier);
        return new EnergyItemCap(stack, b.kind.capacity(b.tier), t.canReceive ? tr : 0, t.canExtract ? tr : 0, b.tier == Tier.CREATIVE);
    }

    @Override
    public long extendedCapacity(ItemStack s) {
        return b.kind == Kind.ENERGY_CELL && b.tier != Tier.CREATIVE ? b.kind.capacity(b.tier) : 0;
    }

    @Override
    public long extendedEnergy(ItemStack s) {
        return b.kind == Kind.ENERGY_CELL && b.tier != Tier.CREATIVE ? EnergyItemCap.get(s) : 0;
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return b.tier == Tier.CREATIVE ? EnumRarity.EPIC : super.getRarity(s);
    }

    @Override
    public boolean hasEffect(ItemStack s) {
        return b.tier == Tier.CREATIVE;
    }

    @Override
    public boolean showDurabilityBar(ItemStack s) {
        return hasItemEnergy() && b.tier != Tier.CREATIVE && EnergyItemCap.get(s) > 0;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack s) {
        return 1 - (double) EnergyItemCap.get(s) / Math.max(1, b.kind.capacity(b.tier));
    }

    @Override
    public int getRGBDurabilityForDisplay(ItemStack s) {
        return 0xE52626;
    }

    // ------------------------------------------------------------------ reactor: 36 blocks
    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (b.kind != Kind.REACTOR) return super.onItemUse(p, w, pos, hand, side, hx, hy, hz);
        if (p instanceof FakePlayer) return EnumActionResult.FAIL;
        if (!w.getBlockState(pos).getBlock().isReplaceable(w, pos)) pos = pos.offset(side);
        ItemStack stack = p.getHeldItem(hand);
        int have = 0;
        for (ItemStack s : p.inventory.mainInventory) if (s.getItem() == this) have += s.getCount();
        for (ItemStack s : p.inventory.offHandInventory) if (s.getItem() == this) have += s.getCount();
        if (have < 36 && !p.capabilities.isCreativeMode) {
            if (!w.isRemote) p.sendStatusMessage(new TextComponentTranslation("chat.powah.not.enough.blocks", TextFormatting.YELLOW + "" + (36 - have) + TextFormatting.RED)
                    .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.RED)), true);
            return EnumActionResult.FAIL;
        }
        for (BlockPos q : BlockPos.getAllInBox(pos.add(-1, 0, -1), pos.add(1, 3, 1)))
            if (!w.getBlockState(q).getBlock().isReplaceable(w, q)) return EnumActionResult.FAIL;
        if (!w.getEntitiesWithinAABB(net.minecraft.entity.EntityLivingBase.class, new AxisAlignedBB(pos).grow(1, 3, 1).expand(0, 0, 0)).isEmpty())
            return EnumActionResult.FAIL;
        if (w.isRemote) return EnumActionResult.SUCCESS;
        ItemStack one = stack.copy();
        EnumActionResult r = super.onItemUse(p, w, pos, hand, EnumFacing.UP, 0.5F, 0, 0.5F);
        if (r == EnumActionResult.SUCCESS && !p.capabilities.isCreativeMode) {
            int need = 35; // super already took one
            ItemStack held = p.getHeldItem(hand);
            int t = Math.min(need, held.getCount());
            held.shrink(t);
            need -= t;
            for (int i = 0; i < p.inventory.getSizeInventory() && need > 0; i++) {
                ItemStack s = p.inventory.getStackInSlot(i);
                if (s.getItem() == this) {
                    int n = Math.min(need, s.getCount());
                    s.shrink(n);
                    need -= n;
                }
            }
        }
        return r;
    }

    // ------------------------------------------------------------------ tooltip
    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag flag) {
        Kind k = b.kind;
        Tier t = b.tier;
        if (t == Tier.CREATIVE) {
            l.add(TextFormatting.LIGHT_PURPLE + I18n.format("info.powah.unlimited"));
            return;
        }
        if (k == Kind.ENERGY_CABLE) {
            Fmt.line(l, "info.lollipop.max.io", "info.lollipop.fe.pet.tick", Fmt.num(k.transfer(t)));
            return;
        }
        if (k.ender()) {
            Fmt.line(l, "info.lollipop.max.io", "info.lollipop.fe.pet.tick", Fmt.num(k.transfer(t)));
            l.add(TextFormatting.GRAY + I18n.format("info.lollipop.max.channels", TextFormatting.DARK_GRAY + "" + PowahConfig.channels[t.ordinal()]));
            NBTTagCompound d = s.hasTagCompound() ? s.getTagCompound().getCompoundTag("PowahData") : new NBTTagCompound();
            if (d.hasKey("owner_name")) l.add(TextFormatting.GRAY + I18n.format("info.lollipop.owner", TextFormatting.YELLOW + d.getString("owner_name")));
            return;
        }
        if (k.capacity(t) > 0 && hasItemEnergy())
            Fmt.line(l, "info.lollipop.stored", "info.lollipop.fe.stored", Fmt.commas(EnergyItemCap.get(s)), Fmt.num(k.capacity(t)));
        else if (k.capacity(t) > 0) Fmt.line(l, "info.lollipop.capacity", "info.lollipop.fe", Fmt.num(k.capacity(t)));
        if (k == Kind.REACTOR) Fmt.line(l, "info.powah.generation.factor", "info.lollipop.fe.pet.tick", Fmt.num(k.generation(t)));
        else if (k.generator()) Fmt.line(l, "info.lollipop.generates", "info.lollipop.fe.pet.tick", Fmt.num(k.generation(t)));
        Transfer tt = k.transferType(t);
        String key = tt == Transfer.EXTRACT ? "info.lollipop.max.extract" : tt == Transfer.RECEIVE ? "info.lollipop.max.receive" : "info.lollipop.max.io";
        if (k.transfer(t) > 0) Fmt.line(l, key, "info.lollipop.fe.pet.tick", Fmt.num(k.transfer(t)));
        if (k == Kind.ENERGY_HOPPER || k == Kind.PLAYER_TRANSMITTER)
            l.add(TextFormatting.GRAY + I18n.format("info.powah.charging.speed", TextFormatting.DARK_GRAY + Fmt.num(k.charging(t))));
        if (k == Kind.REACTOR) l.add(TextFormatting.DARK_GRAY + "36x -> 3x4x3 multiblock");
    }
}
