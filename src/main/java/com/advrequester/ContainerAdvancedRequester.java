package com.advrequester;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerAdvancedRequester extends Container {

    public final TileAdvancedRequester tile;
    private final EntityPlayer player;
    private int syncTicker = 0;

    public ContainerAdvancedRequester(InventoryPlayer playerInv, TileAdvancedRequester tile) {
        this.tile = tile;
        this.player = playerInv.field_70458_d;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                func_75146_a(new Slot(playerInv, col + row * 9 + 9, 18 + col * 18, 139 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            func_75146_a(new Slot(playerInv, col, 18 + col * 18, 197));
        }

        if (this.player instanceof EntityPlayerMP) {
            AdvancedRequesterMod.network.sendTo(new PacketAdvancedRequester.SyncMessage(tile), (EntityPlayerMP) this.player);
        }
    }

    @Override
    public boolean func_75145_c(EntityPlayer player) {
        return player.func_70092_e(
            tile.field_145851_c + 0.5D,
            tile.field_145848_d + 0.5D,
            tile.field_145849_e + 0.5D
        ) <= 64.0D;
    }

    @Override
    public ItemStack func_82846_b(EntityPlayer player, int index) {
        return null;
    }

    @Override
    public void func_75142_b() {
        super.func_75142_b();
        if (this.player instanceof EntityPlayerMP) {
            syncTicker++;
            if (syncTicker >= 20) {
                syncTicker = 0;
                AdvancedRequesterMod.network.sendTo(new PacketAdvancedRequester.SyncMessage(tile), (EntityPlayerMP) this.player);
            }
        }
    }
}
