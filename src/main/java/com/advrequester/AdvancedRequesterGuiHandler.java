package com.advrequester;

import cpw.mods.fml.common.network.IGuiHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class AdvancedRequesterGuiHandler implements IGuiHandler {

    public static final int GUI_ID = 1;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_ID) {
            TileEntity te = world.func_147438_o(x, y, z);
            if (te instanceof TileAdvancedRequester) {
                return new ContainerAdvancedRequester(player.field_71071_by, (TileAdvancedRequester) te);
            }
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_ID) {
            TileEntity te = world.func_147438_o(x, y, z);
            if (te instanceof TileAdvancedRequester) {
                return new GuiAdvancedRequester(player.field_71071_by, (TileAdvancedRequester) te);
            }
        }
        return null;
    }
}
