package com.pride.powah.block;

import com.pride.powah.Powah;
import com.pride.powah.Tier;
import com.pride.powah.item.ItemWrench;
import com.pride.powah.tile.*;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** All Powah machines. Per-kind properties are chosen through {@link #NEXT} because Block's constructor builds the state container. */
public class BlockPowah extends Block {
    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    public static final PropertyDirection HFACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    public static final PropertyBool LIT = PropertyBool.create("lit");
    public static final PropertyBool TOP = PropertyBool.create("top");
    public static final PropertyBool BUILT = PropertyBool.create("built"), CORE = PropertyBool.create("core");
    public static final PropertyBool NORTH = PropertyBool.create("north"), SOUTH = PropertyBool.create("south"),
            EAST = PropertyBool.create("east"), WEST = PropertyBool.create("west"), UP = PropertyBool.create("up"), DOWN = PropertyBool.create("down");
    public static final PropertyBool[] SIDES = {DOWN, UP, NORTH, SOUTH, WEST, EAST};
    private static Kind NEXT;

    public final Kind kind;
    public final Tier tier;

    public static BlockPowah make(Kind kind, Tier tier) {
        NEXT = kind;
        return new BlockPowah(kind, tier);
    }

    private BlockPowah(Kind kind, Tier tier) {
        super(Material.IRON);
        this.kind = kind;
        this.tier = tier;
        setHardness(2.0F);
        setResistance(20.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
        IBlockState s = blockState.getBaseState();
        if (kind.facing == Kind.Facing.ALL) s = s.withProperty(FACING, kind == Kind.ENERGIZING_ROD ? EnumFacing.DOWN : EnumFacing.NORTH);
        // PropertyBool's first value is true: make every default explicit
        if (kind.lit()) s = s.withProperty(LIT, false);
        if (kind == Kind.PLAYER_TRANSMITTER) s = s.withProperty(TOP, false);
        if (kind == Kind.REACTOR) s = s.withProperty(BUILT, false).withProperty(CORE, false);
        setDefaultState(s);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        Kind k = NEXT;
        List<IProperty<?>> p = new ArrayList<>();
        if (k.facing == Kind.Facing.ALL) p.add(FACING);
        if (k.facing == Kind.Facing.HORIZONTAL) p.add(HFACING);
        if (k.lit()) p.add(LIT);
        if (k == Kind.PLAYER_TRANSMITTER) p.add(TOP);
        if (k == Kind.REACTOR) { p.add(BUILT); p.add(CORE); }
        if (k == Kind.ENERGY_CABLE) for (PropertyBool b : SIDES) p.add(b);
        if (k == Kind.SOLAR_PANEL) { p.add(NORTH); p.add(SOUTH); p.add(EAST); p.add(WEST); }
        return new BlockStateContainer(this, p.toArray(new IProperty[0]));
    }

    // ------------------------------------------------------------------ meta
    @Override
    public IBlockState getStateFromMeta(int meta) {
        IBlockState s = getDefaultState();
        if (kind.facing == Kind.Facing.ALL) s = s.withProperty(FACING, EnumFacing.getFront(meta & 7));
        if (kind.facing == Kind.Facing.HORIZONTAL) s = s.withProperty(HFACING, EnumFacing.getHorizontal(meta & 3));
        if (kind.lit()) s = s.withProperty(LIT, (meta & 8) != 0);
        if (kind == Kind.PLAYER_TRANSMITTER) s = s.withProperty(TOP, (meta & 8) != 0);
        if (kind == Kind.REACTOR) s = s.withProperty(CORE, (meta & 1) != 0);
        return s;
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        int m = 0;
        if (kind.facing == Kind.Facing.ALL) m = s.getValue(FACING).getIndex();
        if (kind.facing == Kind.Facing.HORIZONTAL) m = s.getValue(HFACING).getHorizontalIndex();
        if (kind.lit() && s.getValue(LIT)) m |= 8;
        if (kind == Kind.PLAYER_TRANSMITTER && s.getValue(TOP)) m |= 8;
        if (kind == Kind.REACTOR && s.getValue(CORE)) m |= 1;
        return m;
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        if (kind == Kind.ENERGY_CABLE) {
            for (EnumFacing f : EnumFacing.VALUES) s = s.withProperty(SIDES[f.getIndex()], cableAttach(w, pos, f));
        } else if (kind == Kind.SOLAR_PANEL) {
            // Powah: the frame side shows where there is NO neighbour panel of the same block
            s = s.withProperty(NORTH, w.getBlockState(pos.north()).getBlock() != this).withProperty(SOUTH, w.getBlockState(pos.south()).getBlock() != this)
                    .withProperty(EAST, w.getBlockState(pos.east()).getBlock() != this).withProperty(WEST, w.getBlockState(pos.west()).getBlock() != this);
        } else if (kind == Kind.REACTOR) {
            TileEntity te = w.getTileEntity(pos);
            boolean built = te instanceof TileReactor ? ((TileReactor) te).isBuilt() : te instanceof TileReactorPart && ((TileReactorPart) te).built;
            s = s.withProperty(BUILT, built);
        }
        return s;
    }

    public boolean cableAttach(IBlockAccess w, BlockPos pos, EnumFacing f) {
        return w.getBlockState(pos.offset(f)).getBlock() == this || TileCable.canConnectEnergy(w, pos, f);
    }

    public EnumFacing facing(IBlockState s) {
        if (kind.facing == Kind.Facing.ALL) return s.getValue(FACING);
        if (kind.facing == Kind.Facing.HORIZONTAL) return s.getValue(HFACING);
        return EnumFacing.NORTH;
    }

    // ------------------------------------------------------------------ placement
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer, EnumHand hand) {
        IBlockState s = getDefaultState();
        if (kind == Kind.REACTOR) return s.withProperty(CORE, true);
        if (kind.facing == Kind.Facing.HORIZONTAL) return s.withProperty(HFACING, placer.getHorizontalFacing().getOpposite());
        if (kind.facing == Kind.Facing.ALL) {
            // clicked block first, then where the player looks (Powah: nearest looking directions)
            List<EnumFacing> order = new ArrayList<>();
            order.add(side.getOpposite());
            order.add(EnumFacing.getDirectionFromEntityLiving(pos, placer).getOpposite());
            for (EnumFacing f : EnumFacing.VALUES) if (!order.contains(f)) order.add(f);
            for (EnumFacing f : order) {
                IBlockState c = s.withProperty(FACING, f);
                if (!kind.attaches() || TileEnergy.hasEnergyAt(w, pos.offset(f), f.getOpposite())) return c;
            }
            return s.withProperty(FACING, side.getOpposite());
        }
        return s;
    }

    @Override
    public boolean canPlaceBlockAt(World w, BlockPos pos) {
        if (kind == Kind.PLAYER_TRANSMITTER) return super.canPlaceBlockAt(w, pos) && w.getBlockState(pos.up()).getBlock().isReplaceable(w, pos.up());
        return super.canPlaceBlockAt(w, pos);
    }

    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState s) {
        super.onBlockAdded(w, pos, s);
        if (kind == Kind.PLAYER_TRANSMITTER && !s.getValue(TOP) && w.isAirBlock(pos.up()))
            w.setBlockState(pos.up(), getDefaultState().withProperty(TOP, true), 3);
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TileRod) ((TileRod) te).findOrb();
        if (te instanceof TileOrb) ((TileOrb) te).search();
        if (te instanceof TileCable) ((TileCable) te).updateSides();
    }

    @Override
    public void onBlockPlacedBy(World w, BlockPos pos, IBlockState s, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TilePowah) ((TilePowah) te).onPlaced(placer, stack);
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (w.isRemote) return;
        if (kind == Kind.PLAYER_TRANSMITTER) {
            boolean top = s.getValue(TOP);
            if (top ? w.getBlockState(pos.down()).getBlock() != this : w.getBlockState(pos.up()).getBlock() != this) {
                if (!top) dropAsItem(w, pos);
                w.setBlockToAir(pos);
            }
            return;
        }
        if (kind.attaches()) {
            EnumFacing f = s.getValue(FACING);
            if (!TileEnergy.hasEnergyAt(w, pos.offset(f), f.getOpposite())) {
                dropAsItem(w, pos);
                w.setBlockToAir(pos);
                return;
            }
        }
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TileCable) ((TileCable) te).updateSides();
    }

    private void dropAsItem(World w, BlockPos pos) {
        TileEntity te = w.getTileEntity(pos);
        ItemStack st = te instanceof TilePowah ? ((TilePowah) te).storeToStack(new ItemStack(this)) : new ItemStack(this);
        spawnAsEntity(w, pos, st);
    }

    // ------------------------------------------------------------------ interaction
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        ItemStack held = p.getHeldItem(hand);
        if (held.getItem() instanceof ItemWrench) return false; // wrench handles itself (onItemUseFirst)
        if (kind == Kind.PLAYER_TRANSMITTER && s.getValue(TOP)) {
            IBlockState below = w.getBlockState(pos.down());
            return below.getBlock() == this && onBlockActivated(w, pos.down(), below, p, hand, side, hx, hy + 1, hz);
        }
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TileOrb) return ((TileOrb) te).activate(p, hand);
        if (te instanceof TileReactorPart) {
            BlockPos core = ((TileReactorPart) te).corePos;
            TileEntity c = w.getTileEntity(core);
            if (!(c instanceof TileReactor) || !((TileReactor) c).isBuilt()) return false;
            if (!w.isRemote) p.openGui(Powah.INSTANCE, 0, w, core.getX(), core.getY(), core.getZ());
            return true;
        }
        if (te instanceof TileReactor && !((TileReactor) te).isBuilt()) return false;
        if (kind == Kind.ENERGIZING_ROD) return false;
        if (kind == Kind.ENERGY_CABLE) {
            EnumFacing hit = TileCable.hitSide(hx, hy, hz);
            if (hit == null || !TileCable.canConnectEnergy(w, pos, hit)) return false;
            if (!w.isRemote) p.openGui(Powah.INSTANCE, 1 + hit.getIndex(), w, pos.getX(), pos.getY(), pos.getZ());
            return true;
        }
        if (te instanceof TilePowah && ((TilePowah) te).hasGui()) {
            if (!w.isRemote) p.openGui(Powah.INSTANCE, 0, w, pos.getX(), pos.getY(), pos.getZ());
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ drops keep energy/fluids/owner
    @Override
    public boolean removedByPlayer(IBlockState s, World w, BlockPos pos, EntityPlayer p, boolean willHarvest) {
        if (willHarvest) return true;
        return super.removedByPlayer(s, w, pos, p, willHarvest);
    }

    @Override
    public void harvestBlock(World w, EntityPlayer p, BlockPos pos, IBlockState s, @Nullable TileEntity te, ItemStack tool) {
        if (kind == Kind.PLAYER_TRANSMITTER && s.getValue(TOP)) { // breaking the top half drops the transmitter once
            TileEntity below = w.getTileEntity(pos.down());
            if (!w.isRemote && below instanceof TilePowah) spawnAsEntity(w, pos, ((TilePowah) below).storeToStack(new ItemStack(this)));
        }
        super.harvestBlock(w, p, pos, s, te, tool);
        w.setBlockToAir(pos);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess w, BlockPos pos, IBlockState s, int fortune) {
        // top half never drops by itself (upstream #290 dupe: explosions dropped both halves); harvestBlock drops for it
        if (kind == Kind.PLAYER_TRANSMITTER && s.getValue(TOP)) return;
        if (kind == Kind.REACTOR) return; // the multiblock drops all 36 blocks itself (Builder.demolish)
        TileEntity te = w.getTileEntity(pos);
        drops.add(te instanceof TilePowah ? ((TilePowah) te).storeToStack(new ItemStack(this)) : new ItemStack(this));
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TilePowah) ((TilePowah) te).onRemoved();
        super.breakBlock(w, pos, s);
        if (kind == Kind.PLAYER_TRANSMITTER) {
            BlockPos o = s.getValue(TOP) ? pos.down() : pos.up();
            if (w.getBlockState(o).getBlock() == this) w.setBlockToAir(o);
        }
    }

    @Override
    public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos pos, EntityPlayer p) {
        return new ItemStack(this);
    }

    // ------------------------------------------------------------------ tile
    @Override
    public boolean hasTileEntity(IBlockState s) {
        return !(kind == Kind.PLAYER_TRANSMITTER && s.getValue(TOP));
    }

    @Override
    public TileEntity createTileEntity(World w, IBlockState s) {
        switch (kind) {
            case ENERGY_CELL: return new TileEnergyCell();
            case ENDER_CELL: case ENDER_GATE: return new TileEnder();
            case ENERGY_CABLE: return new TileCable();
            case ENERGIZING_ROD: return new TileRod();
            case FURNATOR: return new TileFurnator();
            case MAGMATOR: return new TileMagmator();
            case THERMO_GENERATOR: return new TileThermo();
            case SOLAR_PANEL: return new TileSolar();
            case REACTOR: return s.getValue(CORE) ? new TileReactor() : new TileReactorPart();
            case PLAYER_TRANSMITTER: return new TileTransmitter();
            case ENERGY_HOPPER: return new TileHopper();
            case ENERGY_DISCHARGER: return new TileDischarger();
        }
        return null;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState s) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) {
        TileEntity te = w.getTileEntity(pos);
        return te instanceof TileEnergy ? ((TileEnergy) te).getEnergy().toComparator() : 0;
    }

    @Override
    public int getLightValue(IBlockState s, IBlockAccess w, BlockPos pos) {
        if (kind.lit() && s.getBlock() == this && s.getValue(LIT)) return 13;
        return super.getLightValue(s, w, pos);
    }

    // ------------------------------------------------------------------ shapes (Powah voxel shapes, pixel units)
    private static AxisAlignedBB px(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new AxisAlignedBB(Math.min(x0, x1) / 16, Math.min(y0, y1) / 16, Math.min(z0, z1) / 16, Math.max(x0, x1) / 16, Math.max(y0, y1) / 16, Math.max(z0, z1) / 16);
    }

    /** rotate a box that was defined for facing=DOWN/UP etc. Powah defines one box per facing; we compute from a DOWN template. */
    private static AxisAlignedBB orient(AxisAlignedBB down, EnumFacing f) {
        double x0 = down.minX, y0 = down.minY, z0 = down.minZ, x1 = down.maxX, y1 = down.maxY, z1 = down.maxZ;
        switch (f) {
            case DOWN: return down;
            case UP: return new AxisAlignedBB(x0, 1 - y1, z0, x1, 1 - y0, z1);
            case NORTH: return new AxisAlignedBB(x0, z0, y0, x1, z1, y1);
            case SOUTH: return new AxisAlignedBB(x0, z0, 1 - y1, x1, z1, 1 - y0);
            case WEST: return new AxisAlignedBB(y0, x0, z0, y1, x1, z1);
            default: return new AxisAlignedBB(1 - y1, x0, z0, 1 - y0, x1, z1);
        }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) {
        switch (kind) {
            case SOLAR_PANEL: return px(0, 0, 0, 16, 1, 16);
            case ENERGIZING_ROD: return orient(px(7, 0, 7, 9, 9, 9), s.getValue(FACING));
            case ENDER_GATE: return orient(px(6, 0, 6, 10, 0.5, 10), s.getValue(FACING));
            case ENERGY_HOPPER: return orient(px(0, 0, 0, 16, 12, 16), s.getValue(FACING).getOpposite());
            case ENERGY_CABLE: {
                AxisAlignedBB bb = px(6.25, 6.25, 6.25, 9.75, 9.75, 9.75);
                IBlockState a = getActualState(s, w, pos);
                for (EnumFacing f : EnumFacing.VALUES)
                    if (a.getValue(SIDES[f.getIndex()])) bb = bb.union(orient(px(6.5, 0, 6.5, 9.5, 7, 9.5), f));
                return bb;
            }
            case PLAYER_TRANSMITTER: return s.getValue(TOP) ? px(1, -15, 1, 15, 12, 15).offset(0, 0, 0) : px(1, 1, 1, 15, 16, 15);
            default: return FULL_BLOCK_AABB;
        }
    }

    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB box, List<AxisAlignedBB> out, @Nullable Entity e, boolean actual) {
        if (kind == Kind.ENERGIZING_ROD || kind == Kind.ENDER_GATE || kind == Kind.ENERGY_CABLE) return; // Powah: noCollision
        if (kind == Kind.PLAYER_TRANSMITTER && s.getValue(TOP)) { addCollisionBoxToList(pos, box, out, px(4, 0, 4, 12, 12, 12)); return; }
        addCollisionBoxToList(pos, box, out, s.getBoundingBox(w, pos));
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
        return kind == Kind.ENERGY_CELL || kind == Kind.ENDER_CELL || kind == Kind.FURNATOR || kind == Kind.MAGMATOR || kind == Kind.THERMO_GENERATOR
                || kind == Kind.ENERGY_DISCHARGER ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public boolean canRenderInLayer(IBlockState s, BlockRenderLayer layer) {
        return layer == BlockRenderLayer.CUTOUT || layer == BlockRenderLayer.TRANSLUCENT && (kind == Kind.ENERGIZING_ROD || kind == Kind.ENDER_CELL);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState s) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public IBlockState withRotation(IBlockState s, Rotation r) {
        if (kind.facing == Kind.Facing.ALL) return s.withProperty(FACING, r.rotate(s.getValue(FACING)));
        if (kind.facing == Kind.Facing.HORIZONTAL) return s.withProperty(HFACING, r.rotate(s.getValue(HFACING)));
        return s;
    }

    @Override
    public IBlockState withMirror(IBlockState s, Mirror m) {
        if (kind.facing == Kind.Facing.ALL) return s.withProperty(FACING, m.mirror(s.getValue(FACING)));
        if (kind.facing == Kind.Facing.HORIZONTAL) return s.withProperty(HFACING, m.mirror(s.getValue(HFACING)));
        return s;
    }
}
