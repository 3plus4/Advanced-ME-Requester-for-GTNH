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
    private IIcon iconSide;
    @SideOnly(Side.CLIENT)
    private IIcon iconFront;
    @SideOnly(Side.CLIENT)
    private IIcon iconActive;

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
        this.iconSide = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester");
        this.iconFront = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_front");
        this.iconActive = reg.func_94245_a(AdvancedRequesterMod.MODID + ":advanced_requester_active");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon func_149691_a(int side, int meta) {
        int front = (meta < 2 || meta > 5) ? 3 : meta;
        return (side == front) ? this.iconFront : this.iconSide;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon func_149673_e(IBlockAccess world, int x, int y, int z, int side) {
        int meta = world.func_72805_g(x, y, z);
        int front = (meta < 2 || meta > 5) ? 3 : meta;
        if (side == front) {
            TileEntity te = world.func_147438_o(x, y, z);
            if (te instanceof TileAdvancedRequester && ((TileAdvancedRequester) te).isActive()) {
                return this.iconActive;
            }
            return this.iconFront;
        }
        return this.iconSide;
    }
}
