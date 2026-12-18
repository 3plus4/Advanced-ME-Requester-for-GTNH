package com.advrequester;

import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import com.glodblock.github.common.item.ItemFluidDrop;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public class GuiAdvancedRequester extends GuiContainer {

    private static final ResourceLocation BG = new ResourceLocation(AdvancedRequesterMod.MODID, "textures/gui/advanced_requester.png");

    private static final int BTN_PREV_PAGE = 100;
    private static final int BTN_NEXT_PAGE = 101;
    private static final int BTN_TOGGLE_BASE = 200;

    private final TileAdvancedRequester tile;
    private int currentPage = 0;

    private final GuiTextField[] qtyFields = new GuiTextField[TileAdvancedRequester.ROWS_PER_PAGE];
    private final GuiTextField[] batchFields = new GuiTextField[TileAdvancedRequester.ROWS_PER_PAGE];
    private final GuiButton[] toggleButtons = new GuiButton[TileAdvancedRequester.ROWS_PER_PAGE];
    private GuiButton prevButton;
    private GuiButton nextButton;

    public GuiAdvancedRequester(InventoryPlayer playerInv, TileAdvancedRequester tile) {
        super(new ContainerAdvancedRequester(playerInv, tile));
        this.tile = tile;
        this.field_146999_f = 196;
        this.field_147000_g = 222;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void func_73866_w_() {
        super.func_73866_w_();
        Keyboard.enableRepeatEvents(true);
        this.field_146292_n.clear();

        int left = this.field_147003_i;
        int top = this.field_147009_r;

        this.prevButton = new GuiButton(BTN_PREV_PAGE, left + 124, top + 4, 16, 14, "<");
        this.nextButton = new GuiButton(BTN_NEXT_PAGE, left + 174, top + 4, 16, 14, ">");
        this.field_146292_n.add(this.prevButton);
        this.field_146292_n.add(this.nextButton);

        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int ry = top + 24 + row * 21;
            GuiTextField qf = new GuiTextField(this.field_146289_q, left + 32, ry + 1, 56, 14);
            qf.func_146203_f(12);
            this.qtyFields[row] = qf;

            GuiTextField bf = new GuiTextField(this.field_146289_q, left + 92, ry + 1, 48, 14);
            bf.func_146203_f(10);
            this.batchFields[row] = bf;

            GuiButton tb = new GuiButton(BTN_TOGGLE_BASE + row, left + 144, ry, 44, 16, "");
            this.toggleButtons[row] = tb;
            this.field_146292_n.add(tb);
        }
        refreshFromTile();
    }

    @Override
    public void func_146281_b() {
        super.func_146281_b();
        Keyboard.enableRepeatEvents(false);
    }

    public void refreshFromTile() {
        if (this.qtyFields[0] == null) return;
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
            TileAdvancedRequester.RequestEntry e = tile.entries[slot];
            if (!qtyFields[row].func_146206_l()) {
                qtyFields[row].func_146180_a(e.stack != null ? formatCompact(e.quantity) : "");
            }
            if (!batchFields[row].func_146206_l()) {
                batchFields[row].func_146180_a(e.stack != null ? formatCompact(e.batchSize) : "");
            }
            if (toggleButtons[row] != null) {
                toggleButtons[row].field_146126_j = getStateLabel(e);
            }
        }
        if (prevButton != null) prevButton.field_146124_l = currentPage > 0;
        if (nextButton != null) nextButton.field_146124_l = currentPage < TileAdvancedRequester.PAGES - 1;
    }

    private void switchPage(int newPage) {
        commitFocusedField();
        int clamped = Math.max(0, Math.min(TileAdvancedRequester.PAGES - 1, newPage));
        if (clamped != currentPage) {
            currentPage = clamped;
            for (int r = 0; r < TileAdvancedRequester.ROWS_PER_PAGE; r++) {
                qtyFields[r].func_146195_b(false);
                batchFields[r].func_146195_b(false);
            }
            refreshFromTile();
        }
    }

    private void commitFocusedField() {
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
            if (qtyFields[row].func_146206_l()) {
                long v = parseCompact(qtyFields[row].func_146179_b());
                if (v >= 0) {
                    AdvancedRequesterMod.network.sendToServer(
                        new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_SET_QTY, slot, v, false, null)
                    );
                }
            }
            if (batchFields[row].func_146206_l()) {
                long v = parseCompact(batchFields[row].func_146179_b());
                if (v >= 1) {
                    AdvancedRequesterMod.network.sendToServer(
                        new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_SET_BATCH, slot, v, false, null)
                    );
                }
            }
        }
    }

    @Override
    protected void func_146284_a(GuiButton btn) {
        if (btn.field_146127_k == BTN_PREV_PAGE) {
            switchPage(currentPage - 1);
        } else if (btn.field_146127_k == BTN_NEXT_PAGE) {
            switchPage(currentPage + 1);
        } else if (btn.field_146127_k >= BTN_TOGGLE_BASE && btn.field_146127_k < BTN_TOGGLE_BASE + TileAdvancedRequester.ROWS_PER_PAGE) {
            int row = btn.field_146127_k - BTN_TOGGLE_BASE;
            int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
            AdvancedRequesterMod.network.sendToServer(
                new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_TOGGLE, slot, 0L, false, null)
            );
        }
    }

    @Override
    public void func_146274_d() {
        super.func_146274_d();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            if (wheel > 0) switchPage(currentPage - 1);
            else switchPage(currentPage + 1);
        }
    }

    @Override
    protected void func_73864_a(int mouseX, int mouseY, int button) {
        commitFocusedField();
        int left = this.field_147003_i;
        int top = this.field_147009_r;
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int sx = left + 9;
            int sy = top + 23 + row * 21;
            if (mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18) {
                int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
                if (button == 1) {
                    AdvancedRequesterMod.network.sendToServer(
                        new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_CLEAR, slot, 0L, false, null)
                    );
                } else {
                    ItemStack carried = this.field_146297_k.field_71439_g.field_71071_by.func_70445_o();
                    boolean asFluid = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
                    if (carried != null) {
                        AdvancedRequesterMod.network.sendToServer(
                            new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_SET_STACK, slot, 0L, asFluid, carried)
                        );
                    } else {
                        AdvancedRequesterMod.network.sendToServer(
                            new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_CLEAR, slot, 0L, false, null)
                        );
                    }
                }
                return;
            }
        }

        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            qtyFields[row].func_146192_a(mouseX, mouseY, button);
            batchFields[row].func_146192_a(mouseX, mouseY, button);
        }
        super.func_73864_a(mouseX, mouseY, button);
    }

    @Override
    protected void func_73869_a(char typedChar, int keyCode) {
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            if (qtyFields[row].func_146206_l() || batchFields[row].func_146206_l()) {
                if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                    commitFocusedField();
                    qtyFields[row].func_146195_b(false);
                    batchFields[row].func_146195_b(false);
                    return;
                }
                if (keyCode == Keyboard.KEY_ESCAPE) {
                    qtyFields[row].func_146195_b(false);
                    batchFields[row].func_146195_b(false);
                    return;
                }
                if (qtyFields[row].func_146206_l()) qtyFields[row].func_146201_a(typedChar, keyCode);
                if (batchFields[row].func_146206_l()) batchFields[row].func_146201_a(typedChar, keyCode);
                return;
            }
        }
        super.func_73869_a(typedChar, keyCode);
    }

    @Override
    protected void func_146976_a(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.field_146297_k.func_110434_K().func_110577_a(BG);
        func_73729_b(this.field_147003_i, this.field_147009_r, 0, 0, this.field_146999_f, this.field_147000_g);

        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            qtyFields[row].func_146194_f();
            batchFields[row].func_146194_f();
        }
    }

    @Override
    protected void func_146979_b(int mouseX, int mouseY) {
        String title = StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".gui.title");
        this.field_146289_q.func_78276_b(title, 8, 7, 0x202840);
        String pageStr = (currentPage + 1) + "/" + TileAdvancedRequester.PAGES;
        int pw = this.field_146289_q.func_78256_a(pageStr);
        this.field_146289_q.func_78276_b(pageStr, 157 - pw / 2, 7, 0x202840);

        this.field_146289_q.func_78276_b(StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".gui.hint"), 8, 128, 0x404040);

        RenderHelper.func_74520_c();
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
            ItemStack disp = getDisplayStack(tile.entries[slot].stack);
            if (disp != null) {
                field_146296_j.func_82406_b(this.field_146289_q, this.field_146297_k.func_110434_K(), disp, 10, 24 + row * 21);
            }
        }
        RenderHelper.func_74518_a();

        int relX = mouseX - this.field_147003_i;
        int relY = mouseY - this.field_147009_r;
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int sx = 9;
            int sy = 23 + row * 21;
            if (relX >= sx && relX < sx + 18 && relY >= sy && relY < sy + 18) {
                int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
                TileAdvancedRequester.RequestEntry e = tile.entries[slot];
                List<String> lines = new ArrayList<String>();
                ItemStack disp = getDisplayStack(e.stack);
                if (disp != null) {
                    lines.add(disp.func_82833_r() + (e.stack instanceof IAEFluidStack ? " (Fluid)" : ""));
                    lines.add(StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".gui.slot_num") + " #" + (slot + 1));
                    lines.add(StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".gui.clear_hint"));
                } else {
                    lines.add(StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".gui.empty_slot") + " #" + (slot + 1));
                    lines.add(StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".gui.set_hint"));
                }
                func_146283_a(lines, relX, relY);
                break;
            }
        }
    }

    private static ItemStack getDisplayStack(IAEStack<?> stack) {
        if (stack instanceof IAEItemStack) {
            return ((IAEItemStack) stack).getItemStack();
        }
        if (stack instanceof IAEFluidStack) {
            return ItemFluidDrop.newStack(((IAEFluidStack) stack).getFluidStack());
        }
        return null;
    }

    private static String getStateLabel(TileAdvancedRequester.RequestEntry e) {
        if (e.stack == null) return "-";
        if (!e.enabled) return StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".state.off");
        switch (e.state) {
            case Craft:     return StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".state.craft");
            case Export:    return StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".state.export");
            case Error:
            case CantCraft: return StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".state.error");
            case NotFound:  return StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".state.nopat");
            default:        return StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".state.idle");
        }
    }

    private static String formatCompact(long v) {
        if (v >= 1_000_000_000L && v % 1_000_000_000L == 0) return (v / 1_000_000_000L) + "b";
        if (v >= 1_000_000L && v % 1_000_000L == 0) return (v / 1_000_000L) + "m";
        if (v >= 1_000L && v % 1_000L == 0) return (v / 1_000L) + "k";
        return Long.toString(v);
    }

    private static long parseCompact(String s) {
        if (s == null) return -1L;
        String t = s.trim().toLowerCase();
        if (t.isEmpty()) return 0L;
        long mult = 1L;
        if (t.endsWith("k")) { mult = 1_000L; t = t.substring(0, t.length() - 1); }
        else if (t.endsWith("m")) { mult = 1_000_000L; t = t.substring(0, t.length() - 1); }
        else if (t.endsWith("b")) { mult = 1_000_000_000L; t = t.substring(0, t.length() - 1); }
        try {
            return Long.parseLong(t) * mult;
        } catch (NumberFormatException ex) {
            return -1L;
        }
    }
}
