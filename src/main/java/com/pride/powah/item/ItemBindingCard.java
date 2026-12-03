package com.pride.powah.item;

import com.pride.powah.Content;
import com.pride.powah.PowahConfig;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityEndermite;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Binding Card (same dimension) / Dimensional Binding Card (any dimension) for the Player Transmitter. */
public class ItemBindingCard extends Item {
    public final boolean multiDim;

    public ItemBindingCard(boolean multiDim) {
        this.multiDim = multiDim;
        setMaxStackSize(1);
        addPropertyOverride(new ResourceLocation("powah", "bound"), (s, w, e) -> bound(s) != null ? 1 : 0);
    }

    @Nullable
    public static UUID bound(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey("bound_id") ? UUID.fromString(s.getTagCompound().getString("bound_id")) : null;
    }

    @Nullable
    public static EntityPlayerMP player(World w, ItemStack s) {
        UUID id = bound(s);
        return id == null || w.getMinecraftServer() == null ? null : w.getMinecraftServer().getPlayerList().getPlayerByUUID(id);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        UUID id = bound(s);
        if (id == null) {
            if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
            s.getTagCompound().setString("bound_id", p.getUniqueID().toString());
            s.getTagCompound().setString("bound_name", p.getName());
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        } else if (!id.equals(p.getUniqueID())) {
            if (!w.isRemote) p.sendStatusMessage(new TextComponentTranslation("chat.powah.no.binding", s.getTagCompound().getString("bound_name"))
                    .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.DARK_RED)), true);
            return new ActionResult<>(EnumActionResult.FAIL, s);
        }
        return new ActionResult<>(EnumActionResult.PASS, s);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack s, EntityPlayer p, EntityLivingBase target, EnumHand hand) {
        if (!multiDim && PowahConfig.dimensionalBindingCard && (target.getClass() == EntityEnderman.class || target.getClass() == EntityEndermite.class)) {
            if (!p.world.isRemote) {
                ItemStack held = p.getHeldItem(hand);
                ItemStack dim = new ItemStack(Content.BINDING_CARD_DIM);
                if (held.hasTagCompound()) dim.setTagCompound(held.getTagCompound().copy());
                p.setHeldItem(hand, dim);
                target.playSound(SoundEvents.ENTITY_ENDERMEN_DEATH, 0.5F, 1.0F);
                target.setDead();
            }
            return true;
        }
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        if (bound(s) == null) l.add(TextFormatting.DARK_GRAY + I18n.format("info.powah.click.to.bind"));
        else l.add(TextFormatting.GRAY + I18n.format("info.lollipop.owner", TextFormatting.YELLOW + s.getTagCompound().getString("bound_name")));
    }
}
