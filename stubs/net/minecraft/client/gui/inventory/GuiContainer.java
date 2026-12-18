package net.minecraft.client.gui.inventory;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.inventory.Container;
public abstract class GuiContainer extends GuiScreen {
    protected int field_146999_f;
    protected int field_147000_g;
    protected int field_147003_i;
    protected int field_147009_r;
    public GuiContainer(Container c) {}
    protected abstract void func_146976_a(float pt, int mx, int my);
    protected void func_146979_b(int mx, int my) {}
}
