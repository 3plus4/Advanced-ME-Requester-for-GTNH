package com.advrequester;

import appeng.api.features.LevelState;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEItemStack;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

public class PacketAdvancedRequester {

    public static final int ACT_SET_STACK = 0;
    public static final int ACT_SET_QTY   = 1;
    public static final int ACT_SET_BATCH = 2;
    public static final int ACT_TOGGLE    = 3;
    public static final int ACT_CLEAR     = 4;

    public static class ActionMessage implements IMessage {
        public int x, y, z;
        public int action;
        public int slot;
        public long value;
        public boolean flag;
        public ItemStack stack;

        public ActionMessage() {}

        public ActionMessage(TileAdvancedRequester te, int action, int slot, long value, boolean flag, ItemStack stack) {
            this.x = te.field_145851_c;
            this.y = te.field_145848_d;
            this.z = te.field_145849_e;
            this.action = action;
            this.slot = slot;
            this.value = value;
            this.flag = flag;
            this.stack = stack;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            x = buf.readInt();
            y = buf.readInt();
            z = buf.readInt();
            action = buf.readByte();
            slot = buf.readShort();
            value = buf.readLong();
            flag = buf.readBoolean();
            if (buf.readBoolean()) {
                stack = ByteBufUtils.readItemStack(buf);
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(x);
            buf.writeInt(y);
            buf.writeInt(z);
            buf.writeByte(action);
            buf.writeShort(slot);
            buf.writeLong(value);
            buf.writeBoolean(flag);
            buf.writeBoolean(stack != null);
            if (stack != null) {
                ByteBufUtils.writeItemStack(buf, stack);
            }
        }
    }

    public static class ActionHandler implements IMessageHandler<ActionMessage, IMessage> {
        @Override
        public IMessage onMessage(ActionMessage msg, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().field_147369_b;
            if (player == null || player.field_70170_p == null) return null;
            TileEntity te = player.field_70170_p.func_147438_o(msg.x, msg.y, msg.z);
            if (!(te instanceof TileAdvancedRequester)) return null;
            TileAdvancedRequester req = (TileAdvancedRequester) te;
            switch (msg.action) {
                case ACT_SET_STACK:
                    req.setSlotFromItemStack(msg.slot, msg.stack, msg.flag);
                    break;
                case ACT_SET_QTY:
                    req.setQuantity(msg.slot, msg.value);
                    break;
                case ACT_SET_BATCH:
                    req.setBatchSize(msg.slot, msg.value);
                    break;
                case ACT_TOGGLE:
                    req.toggleEnabled(msg.slot);
                    break;
                case ACT_CLEAR:
                    req.clearSlot(msg.slot);
                    break;
                default:
                    break;
            }
            return new SyncMessage(req);
        }
    }

    public static class SyncMessage implements IMessage {
        public int x, y, z;
        public NBTTagCompound data;

        public SyncMessage() {}

        public SyncMessage(TileAdvancedRequester te) {
            this.x = te.field_145851_c;
            this.y = te.field_145848_d;
            this.z = te.field_145849_e;
            this.data = new NBTTagCompound();
            te.writeToNBT_AdvReq(this.data);
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            x = buf.readInt();
            y = buf.readInt();
            z = buf.readInt();
            data = ByteBufUtils.readTag(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(x);
            buf.writeInt(y);
            buf.writeInt(z);
            ByteBufUtils.writeTag(buf, data);
        }
    }

    public static class SyncHandler implements IMessageHandler<SyncMessage, IMessage> {
        @Override
        public IMessage onMessage(SyncMessage msg, MessageContext ctx) {
            Minecraft mc = Minecraft.func_71410_x();
            if (mc == null || mc.field_71441_e == null || msg.data == null) return null;
            TileEntity te = mc.field_71441_e.func_147438_o(msg.x, msg.y, msg.z);
            if (te instanceof TileAdvancedRequester) {
                TileAdvancedRequester req = (TileAdvancedRequester) te;
                for (int i = 0; i < TileAdvancedRequester.REQ_COUNT; i++) {
                    req.entries[i].stack = null;
                    req.entries[i].quantity = 0L;
                    req.entries[i].batchSize = 1L;
                    req.entries[i].enabled = true;
                    req.entries[i].state = LevelState.None;
                }
                NBTTagList list = msg.data.func_150295_c("AdvRequests", 10);
                LevelState[] states = LevelState.values();
                for (int i = 0; i < list.func_74745_c(); i++) {
                    NBTTagCompound c = list.func_150305_b(i);
                    int slot = c.func_74762_e("Slot");
                    if (slot < 0 || slot >= TileAdvancedRequester.REQ_COUNT) continue;
                    TileAdvancedRequester.RequestEntry e = req.entries[slot];
                    NBTTagCompound st = c.func_74775_l("Stack");
                    boolean isFluid = c.func_74767_n("IsFluid");
                    e.stack = isFluid ? AEFluidStack.loadFluidStackFromNBT(st) : AEItemStack.loadItemStackFromNBT(st);
                    e.quantity = c.func_74763_f("Qty");
                    e.batchSize = Math.max(1L, c.func_74763_f("Batch"));
                    e.enabled = c.func_74767_n("Enabled");
                    int so = c.func_74762_e("State");
                    e.state = (so >= 0 && so < states.length) ? states[so] : LevelState.None;
                }
                if (mc.field_71462_r instanceof GuiAdvancedRequester) {
                    ((GuiAdvancedRequester) mc.field_71462_r).refreshFromTile();
                }
            }
            return null;
        }
    }
}
