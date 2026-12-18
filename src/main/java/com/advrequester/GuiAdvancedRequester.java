package com.advrequester;

import appeng.api.features.LevelState;
import appeng.client.gui.AEBaseGui;
import appeng.client.gui.slots.VirtualMEPhantomSlot;
import com.glodblock.github.client.gui.FCGuiLineField;
import com.glodblock.github.client.gui.FCGuiTextField;
import com.glodblock.github.client.gui.GuiFCImgButton;
import com.glodblock.github.util.FCGuiColors;
import com.glodblock.github.util.NameConst;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.StatCollector;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

@SideOnly(Side.CLIENT)
public class GuiAdvancedRequester extends AEBaseGui {

    private static final int BTN_PREV_PAGE   = 1000;
    private static final int BTN_NEXT_PAGE   = 1001;
    private static final int BTN_ENABLE_BASE = 2000;
    private static final int BTN_DISABL_BASE = 2100;
    private static final int BTN_SUBMIT_BASE = 2200;

    private final TileAdvancedRequester tile;
    private int currentPage = 0;

    private final VirtualMEPhantomSlot[] virtualSlots = new VirtualMEPhantomSlot[TileAdvancedRequester.REQ_COUNT];
    private final FCGuiTextField[] qtyFields = new FCGuiTextField[TileAdvancedRequester.ROWS_PER_PAGE];
    private final FCGuiTextField[] batchFields = new FCGuiTextField[TileAdvancedRequester.ROWS_PER_PAGE];
    private final GuiFCImgButton[] enableBtns = new GuiFCImgButton[TileAdvancedRequester.ROWS_PER_PAGE];
    private final GuiFCImgButton[] disableBtns = new GuiFCImgButton[TileAdvancedRequester.ROWS_PER_PAGE];
    private final GuiFCImgButton[] submitBtns = new GuiFCImgButton[TileAdvancedRequester.ROWS_PER_PAGE];
    private final FCGuiLineField[] statusLines = new FCGuiLineField[TileAdvancedRequester.ROWS_PER_PAGE];

    private GuiButton prevButton;
    private GuiButton nextButton;

    public GuiAdvancedRequester(InventoryPlayer playerInv, TileAdvancedRequester tile) {
        super(new ContainerAdvancedRequester(playerInv, tile));
        this.tile = tile;
        this.field_146999_f = 195; // Exact ae2fc GuiLevelMaintainer width
        this.field_147000_g = 214; // Exact ae2fc GuiLevelMaintainer height
    }

    @Override
    @SuppressWarnings("unchecked")
    public void func_73866_w_() {
        super.func_73866_w_();
        Keyboard.enableRepeatEvents(true);
        this.field_146292_n.clear();

        // Register all 50 native AE2 VirtualMEPhantomSlots (100% identical to ae2fc: NEI drag-drop, fluid drops, amounts!)
        for (int i = 0; i < TileAdvancedRequester.REQ_COUNT; i++) {
            int row = i % TileAdvancedRequester.ROWS_PER_PAGE;
            VirtualMEPhantomSlot vslot = new VirtualMEPhantomSlot(
                27, 20 + row * 19,
                tile.getAEStackInventory(),
                i,
                (slot, type, index) -> true
            );
            vslot.setShowAmount(true);
            vslot.setShowAmountAlways(true);
            vslot.setHidden(i / TileAdvancedRequester.ROWS_PER_PAGE != currentPage);
            this.virtualSlots[i] = vslot;
            registerVirtualSlots(vslot);
        }

        int left = this.field_147003_i;
        int top = this.field_147009_r;

        // Pagination controls neatly placed in top-right header (the ONLY visual difference from ae2fc)
        this.prevButton = new GuiButton(BTN_PREV_PAGE, left + 118, top + 4, 14, 12, "<");
        this.nextButton = new GuiButton(BTN_NEXT_PAGE, left + 158, top + 4, 14, 12, ">");
        this.field_146292_n.add(this.prevButton);
        this.field_146292_n.add(this.nextButton);

        // Exact ae2fc GuiLevelMaintainer row widgets (coordinates 1:1 with ae2fc)
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int yField = top + 19 + row * 19;

            FCGuiTextField qf = new FCGuiTextField(this.field_146289_q, left + 46, yField, 52, 14);
            qf.func_146185_a(false);
            qf.func_146203_f(16);
            this.qtyFields[row] = qf;

            FCGuiTextField bf = new FCGuiTextField(this.field_146289_q, left + 100, yField, 52, 14);
            bf.func_146185_a(false);
            bf.func_146203_f(16);
            this.batchFields[row] = bf;

            GuiFCImgButton en = new GuiFCImgButton(left + 9, top + 20 + row * 19, "ENABLE", "ENABLE", false);
            en.field_146127_k = BTN_ENABLE_BASE + row;
            this.enableBtns[row] = en;
            this.field_146292_n.add(en);

            GuiFCImgButton dis = new GuiFCImgButton(left + 9, top + 20 + row * 19, "DISABLE", "DISABLE", false);
            dis.field_146127_k = BTN_DISABL_BASE + row;
            this.disableBtns[row] = dis;
            this.field_146292_n.add(dis);

            GuiFCImgButton sub = new GuiFCImgButton(left + 152, top + 17 + row * 19, "SUBMIT", "SUBMIT", false);
            sub.field_146127_k = BTN_SUBMIT_BASE + row;
            this.submitBtns[row] = sub;
            this.field_146292_n.add(sub);

            FCGuiLineField line = new FCGuiLineField(this.field_146289_q, left + 47, top + 33 + row * 19, 120);
            this.statusLines[row] = line;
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
        for (int i = 0; i < TileAdvancedRequester.REQ_COUNT; i++) {
            if (this.virtualSlots[i] != null) {
                this.virtualSlots[i].setHidden(i / TileAdvancedRequester.ROWS_PER_PAGE != currentPage);
            }
        }
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
            TileAdvancedRequester.RequestEntry e = tile.entries[slot];
            boolean hasItem = e.stack != null;
            if (!qtyFields[row].func_146206_l()) {
                qtyFields[row].func_146180_a(hasItem ? Long.toString(e.quantity) : "");
            }
            if (!batchFields[row].func_146206_l()) {
                batchFields[row].func_146180_a(hasItem ? Long.toString(e.batchSize) : "");
            }
            enableBtns[row].setVisibility(hasItem && e.enabled);
            disableBtns[row].setVisibility(hasItem && !e.enabled);
            submitBtns[row].setVisibility(hasItem);
            statusLines[row].setColor(getStateColor(e));
        }
        if (prevButton != null) prevButton.field_146124_l = currentPage > 0;
        if (nextButton != null) nextButton.field_146124_l = currentPage < TileAdvancedRequester.PAGES - 1;
    }

    private void switchPage(int newPage) {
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

    private void submitRow(int row) {
        int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
        long q = parseNumber(qtyFields[row].func_146179_b());
        long b = parseNumber(batchFields[row].func_146179_b());
        if (q >= 0) {
            AdvancedRequesterMod.network.sendToServer(
                new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_SET_QTY, slot, q, false)
            );
        }
        if (b >= 1) {
            AdvancedRequesterMod.network.sendToServer(
                new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_SET_BATCH, slot, b, false)
            );
        }
    }

    @Override
    protected void func_146284_a(GuiButton btn) {
        int id = btn.field_146127_k;
        if (id == BTN_PREV_PAGE) {
            switchPage(currentPage - 1);
            return;
        }
        if (id == BTN_NEXT_PAGE) {
            switchPage(currentPage + 1);
            return;
        }
        if (id >= BTN_ENABLE_BASE && id < BTN_ENABLE_BASE + TileAdvancedRequester.ROWS_PER_PAGE) {
            int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + (id - BTN_ENABLE_BASE);
            AdvancedRequesterMod.network.sendToServer(
                new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_SET_ENABLED, slot, 0L, false)
            );
            return;
        }
        if (id >= BTN_DISABL_BASE && id < BTN_DISABL_BASE + TileAdvancedRequester.ROWS_PER_PAGE) {
            int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + (id - BTN_DISABL_BASE);
            AdvancedRequesterMod.network.sendToServer(
                new PacketAdvancedRequester.ActionMessage(tile, PacketAdvancedRequester.ACT_SET_ENABLED, slot, 0L, true)
            );
            return;
        }
        if (id >= BTN_SUBMIT_BASE && id < BTN_SUBMIT_BASE + TileAdvancedRequester.ROWS_PER_PAGE) {
            submitRow(id - BTN_SUBMIT_BASE);
            return;
        }
        super.func_146284_a(btn);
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
                    submitRow(row);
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
    public void drawBG(int offsetX, int offsetY, int mouseX, int mouseY) {
        bindTexture("ae2fc", "gui/level_maintainer.png");
        func_73729_b(offsetX, offsetY, 0, 0, 176, 212);
        for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
            qtyFields[row].func_146194_f();
            batchFields[row].func_146194_f();
            statusLines[row].func_146194_f();
        }
    }

    @Override
    public void drawFG(int offsetX, int offsetY, int mouseX, int mouseY) {
        String title = StatCollector.func_74838_a(AdvancedRequesterMod.MODID + ".gui.title");
        this.field_146289_q.func_78276_b(title, 8, 6, 0x404040);
        String pageStr = (currentPage + 1) + "/" + TileAdvancedRequester.PAGES;
        int pw = this.field_146289_q.func_78256_a(pageStr);
        this.field_146289_q.func_78276_b(pageStr, 145 - pw / 2, 6, 0x404040);
        this.field_146289_q.func_78276_b(StatCollector.func_74838_a("container.inventory"), 8, 118, 0x404040);

        int relX = mouseX - this.field_147003_i;
        int relY = mouseY - this.field_147009_r;
        if (relX >= 47 && relX <= 167) {
            for (int row = 0; row < TileAdvancedRequester.ROWS_PER_PAGE; row++) {
                int barY = 33 + row * 19;
                if (relY >= barY && relY <= barY + 5) {
                    int slot = currentPage * TileAdvancedRequester.ROWS_PER_PAGE + row;
                    String tooltip = buildStatusTooltip(tile.entries[slot]);
                    int wrapW = (int) Math.floor(this.field_146999_f * 0.8D);
                    drawTooltip(relX, relY, this.field_146289_q.func_78280_d(tooltip, wrapW));
                    break;
                }
            }
        }
    }

    private static String buildStatusTooltip(TileAdvancedRequester.RequestEntry e) {
        List<String> lines = new ArrayList<String>();
        lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.title") + "\n");
        LevelState st = (e == null || e.stack == null || !e.enabled) ? LevelState.None : e.state;
        String stateKey;
        switch (st) {
            case Idle:      stateKey = "ae2fc.tooltip.level_maintainer.idle"; break;
            case Craft:     stateKey = "ae2fc.tooltip.level_maintainer.link"; break;
            case Export:    stateKey = "ae2fc.tooltip.level_maintainer.export"; break;
            case Error:     stateKey = "ae2fc.tooltip.level_maintainer.error"; break;
            case NotFound:  stateKey = "ae2fc.tooltip.level_maintainer.not_found"; break;
            case CantCraft: stateKey = "ae2fc.tooltip.level_maintainer.cant_craft"; break;
            default:        stateKey = "ae2fc.tooltip.level_maintainer.none"; break;
        }
        lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.current") + " " + NameConst.i18n(stateKey));
        lines.add("");
        if (GuiScreen.func_146272_n()) {
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.idle"));
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.idle_desc") + "\n");
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.link"));
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.link_desc") + "\n");
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.export"));
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.export_desc") + "\n");
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.error"));
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.error_desc") + "\n");
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.not_found"));
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.not_found_desc") + "\n");
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.cant_craft"));
            lines.add(NameConst.i18n("ae2fc.tooltip.level_maintainer.cant_craft_desc"));
        } else {
            lines.add(NameConst.i18n("ae2fc.tooltip.shift_for_more"));
        }
        return String.join("\n", lines);
    }

    private static int getStateColor(TileAdvancedRequester.RequestEntry e) {
        if (e == null || e.stack == null || !e.enabled) return FCGuiColors.stateNone.getColor();
        switch (e.state) {
            case Idle:      return FCGuiColors.stateIdle.getColor();
            case Craft:     return FCGuiColors.stateCraft.getColor();
            case Export:    return FCGuiColors.stateExport.getColor();
            case Error:
            case CantCraft:
            case NotFound:  return FCGuiColors.stateError.getColor();
            default:        return FCGuiColors.stateNone.getColor();
        }
    }

    private static long parseNumber(String s) {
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
