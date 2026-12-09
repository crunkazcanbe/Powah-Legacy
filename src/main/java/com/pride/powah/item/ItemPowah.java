package com.pride.powah.item;

import com.pride.powah.Content;
import com.pride.powah.Powah;
import com.pride.powah.PowahConfig;
import com.pride.powah.tile.TileSolar;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Plain Powah items + the small behaviours of aerial pearl, photoelectric pane, lens of ender, charged snowball, book. */
public class ItemPowah extends Item {
    private final String id;

    public ItemPowah(String id) {
        this.id = id;
        if (id.equals("charged_snowball")) setMaxStackSize(16);
        if (id.equals("book")) setMaxStackSize(1);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack s, EntityPlayer p, EntityLivingBase t, EnumHand hand) {
        boolean zombie = t.getClass() == EntityZombie.class || t.getClass() == EntityZombieVillager.class || t.getClass() == EntityHusk.class;
        boolean ender = t.getClass() == EntityEnderman.class || t.getClass() == EntityEndermite.class;
        Item give = null;
        if (id.equals("aerial_pearl") && zombie && PowahConfig.playerAerialPearl) give = Content.PLAYER_AERIAL_PEARL;
        if (id.equals("photoelectric_pane") && ender && PowahConfig.lensOfEnder) give = Content.LENS_OF_ENDER;
        if (give == null) return false;
        if (!p.world.isRemote) {
            ItemStack held = p.getHeldItem(hand);
            ItemStack g = new ItemStack(give);
            // last one in hand: swap it. (shrinking to 0 made vanilla's interactOn clear the hand AFTER we had put
            // the new item into that same freed slot, so the player aerial pearl / lens of ender vanished)
            if (!p.capabilities.isCreativeMode && held.getCount() == 1) p.setHeldItem(hand, g);
            else {
                if (!p.capabilities.isCreativeMode) held.shrink(1);
                if (!p.inventory.addItemStackToInventory(g)) p.dropItem(g, false);
            }
            t.playSound(zombie ? SoundEvents.ENTITY_ZOMBIE_DEATH : SoundEvents.ENTITY_ENDERMEN_DEATH, 0.5F, 1.0F);
            t.setDead();
        }
        return true;
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, EnumHand hand) {
        if (!id.equals("lens_of_ender")) return EnumActionResult.PASS;
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TileSolar && !((TileSolar) te).hasLensOfEnder) {
            if (!w.isRemote) {
                ((TileSolar) te).setLens(true);
                if (!p.capabilities.isCreativeMode) p.getHeldItem(hand).shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        if (id.equals("book")) {
            if (w.isRemote) Powah.PROXY.openBook();
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }
        if (id.equals("charged_snowball")) {
            if (!p.capabilities.isCreativeMode) s.shrink(1);
            w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.NEUTRAL, 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
            if (!w.isRemote) {
                EntityChargedSnowball e = new EntityChargedSnowball(w, p);
                e.shoot(p, p.rotationPitch, p.rotationYaw, 0.0F, 1.5F, 1.0F);
                w.spawnEntity(e);
            }
            p.addStat(StatList.getObjectUseStats(this));
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }
        return super.onItemRightClick(w, p, hand);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        String k = "jei.powah." + id;
        if (id.equals("player_aerial_pearl") || id.equals("lens_of_ender")) l.add(net.minecraft.util.text.TextFormatting.DARK_GRAY + I18n.format(k));
    }
}
