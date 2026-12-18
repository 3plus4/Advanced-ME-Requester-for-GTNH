package com.advrequester;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockAdvancedRequester extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon iconFrontOffline;
    @SideOnly(Side.CLIENT)
    private IIcon iconFrontIdle;
    @SideOnly(Side.CLIENT)
    private IIcon iconFrontCrafting;
    @SideOnly(Side.CLIENT)
    private IIcon iconFrontExporting;
    @SideOnly(Side.CLIENT)
    private IIcon iconFrontError;

    @SideOnly(Side.CLIENT)
    private IIcon iconSideOffline;
    @SideOnly(Side.CLIENT)
    private IIcon iconSideIdle;
    @SideOnly(Side.CLIENT)
    private IIcon iconSideCrafting;
    @SideOnly(Side.CLIENT)
    private IIcon iconSideExporting;
    @SideOnly(Side.CLIENT)
    private IIcon iconSideError;

    public BlockAdvancedRequester() {
        super(Material.field_151573_f); // Material.iron
        func_149663_c(AdvancedRequesterMod.MODID + ".advanced_requester");
        func_149647_a(CreativeTabs.field_78028_d); // CreativeTabs.tabRedstone
        func_149711_c(3.5F);
        func_149752_b(10.0F);
    }

    @Override
    public TileEntity func_149915_a(World world, int meta) {
        return new TileAdvancedRequester();
    }

    @Override
    public void func_149689_a(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int dir = MathHelper.func_76128_c((double) (placer.field_70177_z * 4.0F / 360.0F) + 0.5D) & 3;
        int meta;
        switch (dir) {
            case 0: meta = 2; break; // North
            case 1: meta = 5; break; // East
            case 2: meta = 3; break; // South
            default: meta = 4; break; // West
        }
        world.func_72921_c(x, y, z, meta, 2);
        if (!world.field_72995_K && placer instanceof EntityPlayer) {
            TileEntity te = world.func_147438_o(x, y, z);
            if (te instanceof TileAdvancedRequester) {
                ((TileAdvancedRequester) te).getProxy().setOwner((EntityPlayer) placer);
            }
        }
    }

    @Override
    public boolean func_149727_a(World world, int x, int y, int z, EntityPlayer player,
                                 int side, float hitX, float hitY, float hitZ) {
        if (player.func_70093_af()) {
            return false;
        }
        if (!world.field_72995_K) {
            player.openGui(AdvancedRequesterMod.instance, AdvancedRequesterGuiHandler.GUI_ID, world, x, y, z);
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void func_149651_a(IIconRegister reg) {
        this.iconFrontOffline   = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_front");
        this.iconFrontIdle      = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_idle");
        this.iconFrontCrafting  = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_crafting");
        this.iconFrontExporting = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_exporting");
        this.iconFrontError     = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_error");

        this.iconSideOffline    = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_side_offline");
        this.iconSideIdle       = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_side_idle");
        this.iconSideCrafting   = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_side_crafting");
        this.iconSideExporting  = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_side_exporting");
        this.iconSideError      = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_side_error");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon func_149691_a(int side, int meta) {
        int front = (meta < 2 || meta > 5) ? 3 : meta;
        return (side == front) ? this.iconFrontIdle : this.iconSideIdle;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon func_149673_e(IBlockAccess world, int x, int y, int z, int side) {
        int meta = world.func_72805_g(x, y, z);
        int front = (meta < 2 || meta > 5) ? 3 : meta;
        int state = TileAdvancedRequester.VISUAL_OFFLINE;
        TileEntity te = world.func_147438_o(x, y, z);
        if (te instanceof TileAdvancedRequester) {
            state = ((TileAdvancedRequester) te).getVisualState();
        }
        if (side == front) {
            switch (state) {
                case TileAdvancedRequester.VISUAL_IDLE:      return this.iconFrontIdle;
                case TileAdvancedRequester.VISUAL_CRAFTING:  return this.iconFrontCrafting;
                case TileAdvancedRequester.VISUAL_EXPORTING: return this.iconFrontExporting;
                case TileAdvancedRequester.VISUAL_ERROR:     return this.iconFrontError;
                case TileAdvancedRequester.VISUAL_OFFLINE:
                default:                                     return this.iconFrontOffline;
            }
        }
        switch (state) {
            case TileAdvancedRequester.VISUAL_IDLE:      return this.iconSideIdle;
            case TileAdvancedRequester.VISUAL_CRAFTING:  return this.iconSideCrafting;
            case TileAdvancedRequester.VISUAL_EXPORTING: return this.iconSideExporting;
            case TileAdvancedRequester.VISUAL_ERROR:     return this.iconSideError;
            case TileAdvancedRequester.VISUAL_OFFLINE:
            default:                                     return this.iconSideOffline;
        }
    }
}
