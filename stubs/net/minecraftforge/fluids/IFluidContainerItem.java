package net.minecraftforge.fluids;
import net.minecraft.item.ItemStack;
public interface IFluidContainerItem {
    FluidStack getFluid(ItemStack container);
}
