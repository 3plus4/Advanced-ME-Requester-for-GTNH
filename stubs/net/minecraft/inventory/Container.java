package net.minecraft.inventory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
public abstract class Container {
    protected Slot func_75146_a(Slot s) { return s; }
    public abstract boolean func_75145_c(EntityPlayer player);
    public ItemStack func_82846_b(EntityPlayer player, int index) { return null; }
    public void func_75142_b() {}
}
