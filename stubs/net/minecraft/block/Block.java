package net.minecraft.block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
public class Block {
    protected Block(Material m) {}
    public Block func_149663_c(String name) { return this; }
    public Block func_149647_a(CreativeTabs tab) { return this; }
    public Block func_149711_c(float h) { return this; }
    public Block func_149752_b(float r) { return this; }
    public void func_149689_a(World w, int x, int y, int z, EntityLivingBase p, ItemStack s) {}
    public boolean func_149727_a(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) { return false; }
    public void func_149651_a(IIconRegister reg) {}
    public IIcon func_149691_a(int side, int meta) { return null; }
    public IIcon func_149673_e(IBlockAccess w, int x, int y, int z, int side) { return null; }
}
