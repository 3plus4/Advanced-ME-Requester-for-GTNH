package com.advrequester;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.config.CraftingAllow;
import appeng.api.config.CraftingMode;
import appeng.api.features.ILevelViewable;
import appeng.api.features.LevelItemInfo;
import appeng.api.features.LevelState;
import appeng.api.implementations.IPowerChannelState;
import appeng.api.networking.GridFlags;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingCPU;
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
import appeng.me.cache.CraftingGridCache;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.tile.TileEvent;
import appeng.tile.events.TileEventType;
import appeng.tile.grid.AENetworkTile;
import appeng.tile.inventory.IAEStackInventory;
import appeng.tile.inventory.IIAEStackInventory;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEItemStack;
import com.glodblock.github.common.item.ItemFluidDrop;
import com.google.common.collect.ImmutableSet;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Future;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

public class TileAdvancedRequester extends AENetworkTile
        implements IIAEStackInventory, IGridTickable, ICraftingRequester, IPowerChannelState, ILevelViewable {

    public static final int PAGES = 10;
    public static final int ROWS_PER_PAGE = 5;
    public static final int REQ_COUNT = PAGES * ROWS_PER_PAGE; // 50 slots

    public static final int VISUAL_OFFLINE   = 0;
    public static final int VISUAL_IDLE      = 1;
    public static final int VISUAL_CRAFTING  = 2;
    public static final int VISUAL_EXPORTING = 3;
    public static final int VISUAL_ERROR     = 4;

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
    private int firstRequest = 0;
    private boolean isPowered = false;
    private int visualState = VISUAL_OFFLINE;

    public TileAdvancedRequester() {
        for (int i = 0; i < REQ_COUNT; i++) {
            entries[i] = new RequestEntry();
        }
        this.aeInventory = new IAEStackInventory(this, REQ_COUNT, StorageName.NONE) {
            @Override
            public IAEStack<?> getAEStackInSlot(int slot) {
                if (slot < 0 || slot >= REQ_COUNT) return null;
                RequestEntry e = entries[slot];
                if (e.stack == null) return null;
                IAEStack<?> disp = e.stack.copy();
                disp.setStackSize(Math.max(0L, e.quantity));
                return disp;
            }

            @Override
            public void putAEStackInSlot(int slot, IAEStack<?> stack) {
                updateStack(slot, stack);
                super.putAEStackInSlot(slot, stack);
            }

            @Override
            public void markDirty() {
                // handled inside updateStack
            }
        };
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
        saveChanges();
    }

    /**
     * Exact ae2fc TileLevelMaintainer.updateStack behavior:
     * supports IAEItemStack, IAEFluidStack, and AE2FC ItemFluidDrop seamlessly.
     */
    public void updateStack(int idx, IAEStack<?> rawStack) {
        if (idx < 0 || idx >= REQ_COUNT) return;
        RequestEntry e = entries[idx];
        if (rawStack == null) {
            e.clear();
            saveChanges();
            refreshVisualState();
            return;
        }

        IAEStack<?> target = rawStack;
        if (rawStack instanceof IAEItemStack && ItemFluidDrop.isFluidStack((IAEItemStack) rawStack)) {
            FluidStack fs = ItemFluidDrop.getFluidStack(((IAEItemStack) rawStack).getItemStack());
            if (fs != null) {
                target = AEApi.instance().storage().createFluidStack(fs);
            }
        }
        if (target == null) {
            e.clear();
            saveChanges();
            refreshVisualState();
            return;
        }

        boolean same = (e.stack != null && e.stack.isSameType(target));
        if (!same) {
            if (e.pendingJob != null) {
                e.pendingJob.cancel(true);
                e.pendingJob = null;
            }
            if (e.activeLink != null) {
                e.activeLink.cancel();
                e.activeLink = null;
            }
            e.stack = target.copy();
            e.stack.setStackSize(1L);
            if (e.quantity <= 0L) {
                e.quantity = target.getStackSize() > 0L ? target.getStackSize() : 1L;
            }
            if (e.batchSize <= 0L) {
                e.batchSize = 1L;
            }
            e.enabled = true;
            e.state = LevelState.Idle;
        }
        saveChanges();
        refreshVisualState();
    }

    public void syncInventoryDisplayAmounts() {
        // getAEStackInSlot dynamically reads entries[slot] + quantity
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
            IMEMonitor mon = getProxy().getStorage().getMEMonitor(items.getStackType());
            if (mon == null) return items;
            IAEStack<?> leftover = mon.injectItems(items, mode, actionSource);
            if (idx >= 0 && mode == Actionable.MODULATE) {
                if (leftover != null && leftover.getStackSize() > 0) {
                    entries[idx].state = LevelState.Export;
                } else if (link.isDone() || link.isCanceled()) {
                    entries[idx].activeLink = null;
                    entries[idx].state = LevelState.Idle;
                }
                refreshVisualState();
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
            refreshVisualState();
        }
    }

    private int findIndexByLink(ICraftingLink link) {
        if (link == null) return -1;
        for (int i = 0; i < REQ_COUNT; i++) {
            if (entries[i].activeLink == link) return i;
        }
        return -1;
    }

    private boolean isDone(int idx) {
        ICraftingLink link = entries[idx].activeLink;
        return link == null || link.isDone() || link.isCanceled();
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(5, 120, false, true);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        if (!getProxy().isActive() || !getProxy().isPowered()) {
            return TickRateModulation.SLEEP;
        }
        return doWork();
    }

    /**
     * 1:1 faithful port of ae2fc TileLevelMaintainer.doWork() extended to REQ_COUNT = 50:
     * - Checks for available machine-allowed Crafting CPU before planning
     * - Generic getMEMonitor(stack.getStackType()) supporting Items, Fluids, Essentia
     * - Prevents duplicate crafts via cpu.getFinalMultiOutput().isSameType(stack)
     * - Proper isCraftable(crafting, stack) for both Items & Fluids
     * - Skips Level Emitter targets (crafting.canEmitFor)
     * - Round-robin via firstRequest across all 50 slots
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private TickRateModulation doWork() {
        try {
            ICraftingGrid crafting = getProxy().getCrafting();
            CraftingGridCache craftingCache = (crafting instanceof CraftingGridCache) ? (CraftingGridCache) crafting : null;
            IGrid grid = getProxy().getGrid();

            boolean noFreeCpu = true;
            for (ICraftingCPU cpu : crafting.getCpus()) {
                if (canAcceptMachineJob(cpu)) {
                    noFreeCpu = false;
                    break;
                }
            }

            ICraftingJob jobToSubmit = null;
            int submitIndex = -1;
            IAEStack<?> stackToPlan = null;
            int planIndex = -1;

            for (int step = 0; step < REQ_COUNT; step++) {
                int idx = (firstRequest + step) % REQ_COUNT;
                RequestEntry e = entries[idx];
                if (e.stack == null) continue;

                long qty = e.quantity;
                long batch = e.batchSize;
                if (!e.enabled || qty <= 0L || batch <= 0L) {
                    e.state = LevelState.None;
                    continue;
                }

                if (!isDone(idx)) {
                    continue;
                }

                IAEStack<?> batchStack = e.stack.copy();
                batchStack.setStackSize(batch);
                boolean craftable = isCraftable(crafting, batchStack);

                if (e.state != LevelState.Idle) {
                    e.state = LevelState.Idle;
                }
                if (e.activeLink != null) {
                    e.activeLink = null;
                }
                if (!craftable) {
                    e.state = LevelState.NotFound;
                }
                if (noFreeCpu || !craftable) {
                    continue;
                }
                if (crafting.canEmitFor(batchStack)) {
                    continue;
                }

                IMEMonitor mon = getProxy().getStorage().getMEMonitor(batchStack.getStackType());
                if (mon == null) continue;
                IAEStack<?> stored = mon.getStorageList().findPrecise(batchStack);
                long current = (stored == null) ? 0L : stored.getStackSize();
                if (current >= qty) {
                    continue;
                }

                // Skip if any CPU is already crafting the same output
                boolean alreadyCrafting = false;
                for (ICraftingCPU cpu : crafting.getCpus()) {
                    IAEStack<?> out = cpu.getFinalMultiOutput();
                    if (out != null && out.isSameType(batchStack)) {
                        alreadyCrafting = true;
                        break;
                    }
                }
                if (alreadyCrafting) {
                    continue;
                }

                Future<ICraftingJob> future = e.pendingJob;
                if (future == null) {
                    if (stackToPlan == null) {
                        stackToPlan = batchStack;
                        planIndex = idx;
                    }
                } else if (future.isDone()) {
                    e.state = LevelState.Craft;
                    try {
                        ICraftingJob job = future.get();
                        if (job != null) {
                            if (jobToSubmit == null) {
                                jobToSubmit = job;
                                submitIndex = idx;
                            }
                        } else {
                            e.pendingJob = null;
                            e.state = LevelState.Error;
                        }
                    } catch (Exception ex) {
                        e.pendingJob = null;
                        e.state = LevelState.Error;
                    }
                }
            }

            if (jobToSubmit != null && submitIndex >= 0) {
                ICraftingLink link = crafting.submitJob(jobToSubmit, this, null, false, actionSource);
                entries[submitIndex].pendingJob = null;
                if (link != null) {
                    entries[submitIndex].state = LevelState.Craft;
                    entries[submitIndex].activeLink = link;
                } else {
                    entries[submitIndex].state = LevelState.CantCraft;
                }
            } else if (stackToPlan != null && planIndex >= 0) {
                Future<ICraftingJob> f;
                if (craftingCache != null) {
                    f = craftingCache.beginCraftingJob(this.field_145850_b, grid, actionSource, stackToPlan, CraftingMode.STANDARD, false, null);
                } else {
                    f = crafting.beginCraftingJob(this.field_145850_b, grid, actionSource, stackToPlan, null);
                }
                entries[planIndex].pendingJob = f;
                entries[planIndex].state = LevelState.Craft;
                firstRequest = (firstRequest + 1) % REQ_COUNT;
            } else {
                refreshVisualState();
                return TickRateModulation.IDLE;
            }
        } catch (GridAccessException ignored) {
            refreshVisualState();
            return TickRateModulation.SAME;
        }
        refreshVisualState();
        return TickRateModulation.SAME;
    }

    private static boolean isCraftable(ICraftingGrid crafting, IAEStack<?> stack) {
        if (stack == null) return false;
        return crafting.canEmitFor(stack) || crafting.getCraftingMultiPatterns().containsKey(stack);
    }

    private static boolean canAcceptMachineJob(ICraftingCPU cpu) {
        if (cpu == null || cpu.isBusy()) return false;
        if (cpu instanceof CraftingCPUCluster) {
            return ((CraftingCPUCluster) cpu).getCraftingAllowMode() != CraftingAllow.ONLY_PLAYER;
        }
        return true;
    }

    public void setQuantity(int idx, long qty) {
        if (idx < 0 || idx >= REQ_COUNT) return;
        entries[idx].quantity = Math.max(0L, qty);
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
        refreshVisualState();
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
            e.stack.writeToNBTGeneric(st);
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
            IAEStack<?> loaded = IAEStack.fromNBTGeneric(st);
            if (loaded == null) {
                boolean isFluid = c.func_74767_n("IsFluid");
                loaded = isFluid ? AEFluidStack.loadFluidStackFromNBT(st) : AEItemStack.loadItemStackFromNBT(st);
            }
            e.stack = loaded;
            e.quantity = c.func_74763_f("Qty");
            e.batchSize = Math.max(1L, c.func_74763_f("Batch"));
            e.enabled = c.func_74767_n("Enabled");
            int so = c.func_74762_e("State");
            e.state = (so >= 0 && so < vals.length) ? vals[so] : LevelState.None;
            if (c.func_74764_b("Link")) {
                e.activeLink = AEApi.instance().storage().loadCraftingLink(c.func_74775_l("Link"), this);
            }
        }
    }

    @TileEvent(TileEventType.NETWORK_WRITE)
    public void writeToStream_AdvReq(ByteBuf buf) {
        buf.writeBoolean(this.isPowered);
        buf.writeByte(this.visualState);
    }

    @TileEvent(TileEventType.NETWORK_READ)
    public boolean readFromStream_AdvReq(ByteBuf buf) {
        boolean oldP = this.isPowered;
        int oldS = this.visualState;
        this.isPowered = buf.readBoolean();
        this.visualState = buf.readByte();
        return oldP != this.isPowered || oldS != this.visualState;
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
        int nextState = computeVisualState(now);
        if (now != this.isPowered || nextState != this.visualState) {
            this.isPowered = now;
            this.visualState = nextState;
            markForUpdate();
        }
    }

    private void refreshVisualState() {
        int nextState = computeVisualState(this.isPowered);
        if (nextState != this.visualState) {
            this.visualState = nextState;
            if (this.field_145850_b != null && !this.field_145850_b.field_72995_K) {
                markForUpdate();
            }
        }
    }

    public int computeVisualState(boolean powered) {
        if (!powered) {
            return VISUAL_OFFLINE;
        }
        boolean hasCraft = false;
        boolean hasExport = false;
        for (int i = 0; i < REQ_COUNT; i++) {
            RequestEntry e = entries[i];
            if (e == null || e.stack == null || !e.enabled) continue;
            if (e.state == LevelState.Error || e.state == LevelState.CantCraft || e.state == LevelState.NotFound) {
                return VISUAL_ERROR;
            }
            if (e.state == LevelState.Export) {
                hasExport = true;
            } else if (e.state == LevelState.Craft || e.activeLink != null || e.pendingJob != null) {
                hasCraft = true;
            }
        }
        if (hasExport) return VISUAL_EXPORTING;
        if (hasCraft) return VISUAL_CRAFTING;
        return VISUAL_IDLE;
    }

    public int getVisualState() {
        return this.visualState;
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
