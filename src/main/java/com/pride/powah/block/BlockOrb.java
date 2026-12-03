package com.pride.powah.block;

import com.pride.powah.tile.TileOrb;
import com.pride.powah.tile.TilePowah;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Energizing Orb: facing = the block it sits on (default DOWN = on the floor). */
public class BlockOrb extends Block {
    public static final PropertyDirection FACING = BlockPowah.FACING;

    public BlockOrb() {
        super(Material.IRON);
        setHardness(2.0F);
        setResistance(20.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.DOWN));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int m) {
        return getDefaultState().withProperty(FACING, EnumFacing.getFront(m & 7));
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer, EnumHand hand) {
        return getDefaultState().withProperty(FACING, side.getOpposite());
    }

    @Override
    public boolean hasTileEntity(IBlockState s) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World w, IBlockState s) {
        return new TileOrb();
    }

    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState s) {
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TileOrb) ((TileOrb) te).search();
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (p.getHeldItem(hand).getItem() instanceof com.pride.powah.item.ItemWrench) return false;
        TileEntity te = w.getTileEntity(pos);
        return te instanceof TileOrb && ((TileOrb) te).activate(p, hand);
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TilePowah) ((TilePowah) te).onRemoved();
        super.breakBlock(w, pos, s);
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState s) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) {
        TileEntity te = w.getTileEntity(pos);
        return te instanceof TileOrb ? ((TileOrb) te).nonEmpty() : 0;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) {
        switch (s.getValue(FACING)) {
            case UP: return new AxisAlignedBB(2.5 / 16, 1.77 / 16, 2.5 / 16, 13.5 / 16, 1, 13.5 / 16);
            case NORTH: return new AxisAlignedBB(2.5 / 16, 2.5 / 16, 0, 13.5 / 16, 13.5 / 16, 14.23 / 16);
            case SOUTH: return new AxisAlignedBB(2.5 / 16, 2.5 / 16, 1.77 / 16, 13.5 / 16, 13.5 / 16, 1);
            case WEST: return new AxisAlignedBB(0, 2.5 / 16, 2.5 / 16, 14.23 / 16, 13.5 / 16, 13.5 / 16);
            case EAST: return new AxisAlignedBB(1.77 / 16, 2.5 / 16, 2.5 / 16, 1, 13.5 / 16, 13.5 / 16);
            default: return new AxisAlignedBB(2.5 / 16, 0, 2.5 / 16, 13.5 / 16, 14.23 / 16, 13.5 / 16);
        }
    }

    @Override
    public boolean isOpaqueCube(IBlockState s) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState s) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos pos, EnumFacing f) {
        return BlockFaceShape.UNDEFINED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    @Override
    public IBlockState withRotation(IBlockState s, Rotation r) {
        return s.withProperty(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState s, Mirror m) {
        return s.withProperty(FACING, m.mirror(s.getValue(FACING)));
    }
}
