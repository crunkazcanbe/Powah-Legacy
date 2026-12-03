package com.pride.powah.item;

import com.pride.powah.PowahConfig;
import com.pride.powah.block.BlockOrb;
import com.pride.powah.block.BlockPowah;
import com.pride.powah.block.Kind;
import com.pride.powah.tile.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Powah wrench. Modes (shift + right click air): CONFIG (cable side I/O), ROTATE (machine facing), LINK (rod -> orb).
 * Shift + right click a Powah machine = pick it up with its energy.
 */
public class ItemWrench extends Item {
    public static final String[] MODES = {"config", "rotate", "link"};

    public ItemWrench() {
        setMaxStackSize(1);
    }

    public static int mode(ItemStack s) {
        return s.hasTagCompound() ? Math.floorMod(s.getTagCompound().getInteger("mode"), MODES.length) : 0;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        if (p.isSneaking()) {
            if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
            s.getTagCompound().setInteger("mode", (mode(s) + 1) % MODES.length);
            if (!w.isRemote) p.sendStatusMessage(new TextComponentTranslation("info.powah.wrench.mode",
                    new TextComponentTranslation("info.powah.wrench.mode." + MODES[mode(s)])), true);
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }
        return super.onItemRightClick(w, p, hand);
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        IBlockState st = w.getBlockState(pos);
        Block b = st.getBlock();
        if (!(b instanceof BlockPowah) && !(b instanceof BlockOrb)) return EnumActionResult.PASS;
        if (p.isSneaking()) { // dismantle, keeping energy
            if (w.isRemote) return EnumActionResult.SUCCESS;
            if (b instanceof BlockPowah && ((BlockPowah) b).kind == Kind.REACTOR) {
                TileEntity te = w.getTileEntity(pos);
                if (te instanceof TileReactorPart) { TileReactor c = ((TileReactorPart) te).core(); if (c != null) c.demolish(); else w.destroyBlock(pos, true); }
                else if (te instanceof TileReactor) ((TileReactor) te).demolish();
                return EnumActionResult.SUCCESS;
            }
            TileEntity te = w.getTileEntity(pos);
            ItemStack drop = te instanceof TilePowah ? ((TilePowah) te).storeToStack(new ItemStack(b)) : new ItemStack(b);
            if (te instanceof TilePowah) ((TilePowah) te).onRemoved();
            w.setBlockToAir(pos);
            if (!p.capabilities.isCreativeMode) Block.spawnAsEntity(w, pos, drop);
            w.playSound(null, pos, st.getBlock().getSoundType(st, w, pos, p).getBreakSound(), SoundCategory.BLOCKS, 1, 0.8F);
            return EnumActionResult.SUCCESS;
        }
        int mode = mode(s);
        TileEntity te = w.getTileEntity(pos);
        if (mode == 2) { // link
            NBTTagCompound tag = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
            s.setTagCompound(tag);
            if (te instanceof TileRod) {
                if (!w.isRemote) {
                    tag.setTag("link_rod", NBTUtil.createPosTag(pos));
                    p.sendStatusMessage(new TextComponentTranslation("chat.powah.wrench.link.start").setStyle(new Style().setColor(TextFormatting.YELLOW)), true);
                }
                return EnumActionResult.SUCCESS;
            }
            if (te instanceof TileOrb && tag.hasKey("link_rod")) {
                if (!w.isRemote) {
                    BlockPos rod = NBTUtil.getPosFromTag(tag.getCompoundTag("link_rod"));
                    TileEntity r = w.getTileEntity(rod);
                    if (r instanceof TileRod && Math.sqrt(rod.distanceSq(pos)) <= PowahConfig.energizingRange) {
                        ((TileRod) r).setOrbPos(pos);
                        p.sendStatusMessage(new TextComponentTranslation("chat.powah.wrench.link.done").setStyle(new Style().setColor(TextFormatting.GOLD)), true);
                    } else p.sendStatusMessage(new TextComponentTranslation("chat.powah.wrench.link.fail").setStyle(new Style().setColor(TextFormatting.RED)), true);
                    tag.removeTag("link_rod");
                }
                return EnumActionResult.SUCCESS;
            }
            return EnumActionResult.PASS;
        }
        if (mode == 0 && te instanceof TileCable) {
            EnumFacing hit = TileCable.hitSide(hx, hy, hz);
            if (hit != null && !w.isRemote) {
                ((TileCable) te).nextSide(hit);
                ((TileCable) te).sync();
                p.sendStatusMessage(new TextComponentTranslation(((TileCable) te).side(hit).key()), true);
            }
            return EnumActionResult.SUCCESS;
        }
        if (mode == 1) {
            IBlockState rot = rotate(w, pos, st);
            if (rot != st) {
                if (!w.isRemote) w.setBlockState(pos, rot, 3);
                return EnumActionResult.SUCCESS;
            }
        }
        return EnumActionResult.PASS;
    }

    private static IBlockState rotate(World w, BlockPos pos, IBlockState st) {
        for (net.minecraft.block.properties.IProperty<?> prop : st.getPropertyKeys()) {
            if (!prop.getName().equals("facing")) continue;
            @SuppressWarnings("unchecked") net.minecraft.block.properties.IProperty<EnumFacing> fp = (net.minecraft.block.properties.IProperty<EnumFacing>) prop;
            EnumFacing cur = st.getValue(fp), next = cur;
            boolean attaches = st.getBlock() instanceof BlockPowah && ((BlockPowah) st.getBlock()).kind.attaches();
            for (int i = 0; i < 6; i++) {
                next = EnumFacing.VALUES[(next.ordinal() + 1) % 6];
                if (!fp.getAllowedValues().contains(next)) continue;
                if (attaches && !TileEnergy.hasEnergyAt(w, pos.offset(next), next.getOpposite())) continue;
                return st.withProperty(fp, next);
            }
        }
        return st;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        l.add(I18n.format("info.powah.wrench.mode", TextFormatting.YELLOW + I18n.format("info.powah.wrench.mode." + MODES[mode(s)])));
        l.add(TextFormatting.DARK_GRAY + "Shift + right click air: change mode");
        l.add(TextFormatting.DARK_GRAY + "Shift + right click machine: pick it up (keeps energy)");
    }
}
