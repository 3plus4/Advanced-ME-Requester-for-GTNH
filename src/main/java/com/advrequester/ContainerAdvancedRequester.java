package com.advrequester;

import appeng.container.AEBaseContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;

public class ContainerAdvancedRequester extends AEBaseContainer {

    public final TileAdvancedRequester tile;
    private final EntityPlayer player;
    private int syncTicker = 0;

    public ContainerAdvancedRequester(InventoryPlayer playerInv, TileAdvancedRequester tile) {
        super(playerInv, tile, null);
        this.tile = tile;
        this.player = playerInv.field_70458_d;
        bindPlayerInventory(playerInv, 0, 130);

        if (this.player instanceof EntityPlayerMP) {
            AdvancedRequesterMod.network.sendTo(new PacketAdvancedRequester.SyncMessage(tile), (EntityPlayerMP) this.player);
        }
    }

    public TileAdvancedRequester getTile() {
        return this.tile;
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
