package com.advrequester;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.features.ILevelViewable;
import appeng.api.features.LevelItemInfo;
import appeng.api.features.LevelState;
import appeng.api.implementations.IPowerChannelState;
import appeng.api.networking.GridFlags;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.crafting.ICraftingJob;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.crafting.ICraftingRequester;
import appeng.api.networking.events.MENetworkBootingStatusChange;
import appeng.api.networking.events.MENetworkEventSubscribe;
import appeng.api.networking.events.MENetworkPowerStatusChange;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.security.MachineSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.StorageName;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import appeng.me.GridAccessException;
import appeng.tile.TileEvent;
import appeng.tile.events.TileEventType;
import appeng.tile.grid.AENetworkTile;
import appeng.tile.inventory.IAEStackInventory;
import appeng.tile.inventory.IIAEStackInventory;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEItemStack;
import com.google.common.collect.ImmutableSet;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Future;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

public class TileAdvancedRequester extends AENetworkTile
        implements IIAEStackInventory, IGridTickable, ICraftingRequester, IPowerChannelState, ILevelViewable {

    public static final int PAGES = 10;
    public static final int ROWS_PER_PAGE = 5;
    public static final int REQ_COUNT = PAGES * ROWS_PER_PAGE; // 50 slots

    private static final int SLOTS_PER_TICK_BATCH = 5;

    public static class RequestEntry {
        public IAEStack<?> stack;
        public long quantity = 0L;
        public long batchSize = 1L;
        public boolean enabled = true;
        public LevelState state = LevelState.None;
        public Future<ICraftingJob> pendingJob;
        public ICraftingLink activeLink;

        public void clear() {
            if (this.pendingJob != null) {
                this.pendingJob.cancel(true);
                this.pendingJob = null;
            }
            if (this.activeLink != null) {
                this.activeLink.cancel();
                this.activeLink = null;
            }
            this.stack = null;
            this.quantity = 0L;
            this.batchSize = 1L;
            this.enabled = true;
            this.state = LevelState.None;
        }
    }

    public final RequestEntry[] entries = new RequestEntry[REQ_COUNT];
    private final IAEStackInventory aeInventory;
    private final BaseActionSource actionSource = new MachineSource(this);
    private int cursor = 0;
    private boolean isPowered = false;
    private boolean syncingInventory = false;

    public TileAdvancedRequester() {
        for (int i = 0; i < REQ_COUNT; i++) {
            entries[i] = new RequestEntry();
        }
        this.aeInventory = new IAEStackInventory(this, REQ_COUNT, StorageName.NONE);
        getProxy().setIdlePowerUsage(4.0D);
        getProxy().setFlags(GridFlags.REQUIRE_CHANNEL);
    }

    public IAEStackInventory getAEStackInventory() {
        return this.aeInventory;
    }

    @Override
    public IAEStackInventory getAEInventoryByName(StorageName name) {
        return this.aeInventory;
    }

    @Override
    public void saveAEStackInv() {
        if (syncingInventory) return;
        for (int i = 0; i < REQ_COUNT; i++) {
            IAEStack<?> invStack = aeInventory.getAEStackInSlot(i);
            RequestEntry e = entries[i];
            if (invStack == null) {
                if (e.stack != null) {
                    e.clear();
                }
            } else {
                boolean changed = (e.stack == null || !e.stack.equals(invStack));
                if (changed) {
                    if (e.pendingJob != null) {
                        e.pendingJob.cancel(true);
                        e.pendingJob = null;
                    }
                    if (e.activeLink != null) {
                        e.activeLink.cancel();
                        e.activeLink = null;
                    }
                    e.stack = invStack.copy();
                    e.stack.setStackSize(1L);
                    if (e.quantity <= 0L) e.quantity = invStack.getStackSize() > 0L ? invStack.getStackSize() : 1L;
                    if (e.batchSize <= 0L) e.batchSize = 1L;
                    e.enabled = true;
                    e.state = LevelState.Idle;
                }
            }
        }
        syncInventoryDisplayAmounts();
        saveChanges();
    }

    public void syncInventoryDisplayAmounts() {
        syncingInventory = true;
        try {
            for (int i = 0; i < REQ_COUNT; i++) {
                RequestEntry e = entries[i];
                if (e.stack == null) {
                    aeInventory.putAEStackInSlot(i, null);
                } else {
                    IAEStack<?> disp = e.stack.copy();
                    disp.setStackSize(Math.max(0L, e.quantity));
                    aeInventory.putAEStackInSlot(i, disp);
                }
            }
        } finally {
            syncingInventory = false;
        }
    }

    @Override
    public ImmutableSet<ICraftingLink> getRequestedJobs() {
        Set<ICraftingLink> links = new HashSet<ICraftingLink>();
        for (RequestEntry e : entries) {
            if (e.activeLink != null) {
                links.add(e.activeLink);
            }
        }
        return ImmutableSet.copyOf(links);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public IAEStack<?> injectCraftedItems(ICraftingLink link, IAEStack<?> items, Actionable mode) {
        if (items == null) return null;
        int idx = findIndexByLink(link);
        try {
            IStorageGrid storage = getProxy().getStorage();
            IAEStack<?> leftover;
            if (items instanceof IAEFluidStack) {
                IMEMonitor mon = storage.getFluidInventory();
                leftover = mon.injectItems(items, mode, actionSource);
            } else {
                IMEMonitor mon = storage.getItemInventory();
                leftover = mon.injectItems(items, mode, actionSource);
            }
            if (idx >= 0 && mode == Actionable.MODULATE) {
                if (leftover != null && leftover.getStackSize() > 0) {
                    entries[idx].state = LevelState.Export;
                } else if (link.isDone() || link.isCanceled()) {
                    entries[idx].activeLink = null;
                    entries[idx].state = LevelState.Idle;
                }
            }
            return leftover;
        } catch (GridAccessException e) {
            return items;
        }
    }

    @Override
    public void jobStateChange(ICraftingLink link) {
        int idx = findIndexByLink(link);
        if (idx >= 0) {
            if (link.isDone() || link.isCanceled()) {
                entries[idx].activeLink = null;
                entries[idx].state = entries[idx].enabled ? LevelState.Idle : LevelState.None;
            }
            saveChanges();
        }
    }

    private int findIndexByLink(ICraftingLink link) {
        if (link == null) return -1;
        for (int i = 0; i < REQ_COUNT; i++) {
            if (entries[i].activeLink == link) return i;
        }
        return -1;
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(10, 40, false, false);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        if (!getProxy().isActive() || !getProxy().isPowered()) {
            return TickRateModulation.SLEEP;
        }
        return doWork();
    }

    private TickRateModulation doWork() {
        boolean anyActive = false;
        try {
            IGrid grid = getProxy().getGrid();
            ICraftingGrid crafting = getProxy().getCrafting();
            IStorageGrid storage = getProxy().getStorage();

            for (int step = 0; step < SLOTS_PER_TICK_BATCH; step++) {
                int idx = (cursor + step) % REQ_COUNT;
                RequestEntry e = entries[idx];
                if (e.stack == null || !e.enabled || e.quantity <= 0 || e.batchSize <= 0) {
                    if (e.state != LevelState.None) e.state = LevelState.None;
                    continue;
                }
                anyActive = true;

                if (e.activeLink != null) {
                    if (e.activeLink.isDone() || e.activeLink.isCanceled()) {
                        e.activeLink = null;
                        e.state = LevelState.Idle;
                    } else {
                        e.state = LevelState.Craft;
                        continue;
                    }
                }

                if (e.pendingJob != null) {
                    if (e.pendingJob.isDone()) {
                        try {
                            ICraftingJob job = e.pendingJob.get();
                            e.pendingJob = null;
                            if (job != null && !job.isSimulation()) {
                                ICraftingLink link = crafting.submitJob(job, this, null, false, actionSource);
                                if (link != null) {
                                    e.activeLink = link;
                                    e.state = LevelState.Craft;
                                } else {
                                    e.state = LevelState.CantCraft;
                                }
                            } else {
                                e.state = LevelState.Error;
                            }
                        } catch (Exception ex) {
                            e.pendingJob = null;
                            e.state = LevelState.Error;
                        }
                    } else {
                        e.state = LevelState.Craft;
                    }
                    continue;
                }

                long current = 0L;
                if (e.stack instanceof IAEFluidStack) {
                    IMEMonitor<IAEFluidStack> mon = storage.getFluidInventory();
                    IAEFluidStack stored = mon.getStorageList().findPrecise((IAEFluidStack) e.stack);
                    if (stored != null) current = stored.getStackSize();
                } else if (e.stack instanceof IAEItemStack) {
                    IMEMonitor<IAEItemStack> mon = storage.getItemInventory();
                    IAEItemStack stored = mon.getStorageList().findPrecise((IAEItemStack) e.stack);
                    if (stored != null) current = stored.getStackSize();
                }

                if (current >= e.quantity) {
                    e.state = LevelState.Idle;
                    continue;
                }

                if (e.stack instanceof IAEItemStack
                        && !crafting.canEmitFor(e.stack)
                        && crafting.getCraftingFor((IAEItemStack) e.stack, null, 0, this.field_145850_b).isEmpty()) {
                    e.state = LevelState.NotFound;
                    continue;
                }

                IAEStack<?> toCraft = e.stack.copy();
                toCraft.setStackSize(e.batchSize);
                e.pendingJob = crafting.beginCraftingJob(this.field_145850_b, grid, actionSource, toCraft, null);
                e.state = LevelState.Craft;
            }
            cursor = (cursor + SLOTS_PER_TICK_BATCH) % REQ_COUNT;
        } catch (GridAccessException ex) {
            return TickRateModulation.SLOWER;
        }
        return anyActive ? TickRateModulation.SAME : TickRateModulation.SLOWER;
    }

    public void setQuantity(int idx, long qty) {
        if (idx < 0 || idx >= REQ_COUNT) return;
        entries[idx].quantity = Math.max(0L, qty);
        syncInventoryDisplayAmounts();
        saveChanges();
    }

    public void setBatchSize(int idx, long batch) {
        if (idx < 0 || idx >= REQ_COUNT) return;
        entries[idx].batchSize = Math.max(1L, batch);
        saveChanges();
    }

    public void setEnabled(int idx, boolean enabled) {
        if (idx < 0 || idx >= REQ_COUNT) return;
        RequestEntry e = entries[idx];
        e.enabled = enabled;
        if (!e.enabled) {
            if (e.pendingJob != null) {
                e.pendingJob.cancel(true);
                e.pendingJob = null;
            }
            e.state = LevelState.None;
        } else if (e.stack != null) {
            e.state = LevelState.Idle;
        }
        saveChanges();
    }

    @TileEvent(TileEventType.WORLD_NBT_WRITE)
    public void writeToNBT_AdvReq(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < REQ_COUNT; i++) {
            RequestEntry e = entries[i];
            if (e.stack == null) continue;
            NBTTagCompound c = new NBTTagCompound();
            c.func_74768_a("Slot", i);
            NBTTagCompound st = new NBTTagCompound();
            c.func_74757_a("IsFluid", e.stack instanceof IAEFluidStack);
            e.stack.writeToNBT(st);
            c.func_74782_a("Stack", st);
            c.func_74772_a("Qty", e.quantity);
            c.func_74772_a("Batch", e.batchSize);
            c.func_74757_a("Enabled", e.enabled);
            c.func_74768_a("State", e.state.ordinal());
            if (e.activeLink != null) {
                NBTTagCompound lnk = new NBTTagCompound();
                e.activeLink.writeToNBT(lnk);
                c.func_74782_a("Link", lnk);
            }
            list.func_74742_a(c);
        }
        tag.func_74782_a("AdvRequests", list);
    }

    @TileEvent(TileEventType.WORLD_NBT_READ)
    public void readFromNBT_AdvReq(NBTTagCompound tag) {
        for (int i = 0; i < REQ_COUNT; i++) {
            entries[i] = new RequestEntry();
        }
        NBTTagList list = tag.func_150295_c("AdvRequests", 10);
        LevelState[] vals = LevelState.values();
        for (int i = 0; i < list.func_74745_c(); i++) {
            NBTTagCompound c = list.func_150305_b(i);
            int slot = c.func_74762_e("Slot");
            if (slot < 0 || slot >= REQ_COUNT) continue;
            RequestEntry e = entries[slot];
            NBTTagCompound st = c.func_74775_l("Stack");
            boolean isFluid = c.func_74767_n("IsFluid");
            e.stack = isFluid ? AEFluidStack.loadFluidStackFromNBT(st) : AEItemStack.loadItemStackFromNBT(st);
            e.quantity = c.func_74763_f("Qty");
            e.batchSize = Math.max(1L, c.func_74763_f("Batch"));
            e.enabled = c.func_74767_n("Enabled");
            int so = c.func_74762_e("State");
            e.state = (so >= 0 && so < vals.length) ? vals[so] : LevelState.None;
            if (c.func_74764_b("Link")) {
                e.activeLink = AEApi.instance().storage().loadCraftingLink(c.func_74775_l("Link"), this);
            }
        }
        syncInventoryDisplayAmounts();
    }

    @TileEvent(TileEventType.NETWORK_WRITE)
    public void writeToStream_AdvReq(ByteBuf buf) {
        buf.writeBoolean(this.isPowered);
    }

    @TileEvent(TileEventType.NETWORK_READ)
    public boolean readFromStream_AdvReq(ByteBuf buf) {
        boolean old = this.isPowered;
        this.isPowered = buf.readBoolean();
        return old != this.isPowered;
    }

    @MENetworkEventSubscribe
    public void onPowerChange(MENetworkPowerStatusChange ev) {
        updatePowerState();
    }

    @MENetworkEventSubscribe
    public void onBootChange(MENetworkBootingStatusChange ev) {
        updatePowerState();
    }

    private void updatePowerState() {
        boolean now = getProxy().isPowered() && getProxy().isActive();
        if (now != this.isPowered) {
            this.isPowered = now;
            markForUpdate();
        }
    }

    @Override
    public boolean isPowered() {
        return this.isPowered;
    }

    @Override
    public boolean isActive() {
        return this.isPowered;
    }

    @Override
    public LevelItemInfo[] getLevelItemInfoList() {
        LevelItemInfo[] out = new LevelItemInfo[REQ_COUNT];
        for (int i = 0; i < REQ_COUNT; i++) {
            RequestEntry e = entries[i];
            if (e.stack != null) {
                out[i] = new LevelItemInfo(e.stack, e.quantity, e.batchSize, e.state);
            }
        }
        return out;
    }

    @Override
    public TileEntity getTile() {
        return this;
    }

    @Override
    public ForgeDirection getSide() {
        return ForgeDirection.UNKNOWN;
    }

    @Override
    public int rowSize() {
        return ROWS_PER_PAGE;
    }
}
