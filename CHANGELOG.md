# Changelog

## v1.3.3
- Removed the central window from the 5 non-front faces, keeping clean Modernity-29x AE2 casing with animated state-colored 4-corner LEDs on sides/top/bottom (central animated window remains front-only).

## v1.3.2
- Fixed per-row status bar coloring (`FCGuiLineField.setColor` using `ae2fc` `FCGuiColors`) and added 1:1 `ae2fc` status hover tooltips (including Shift-expanded state legend).
- Extended 5-state animated window textures to all 6 faces (`advanced_requester_side_offline/idle/crafting/exporting/error.png` + `.mcmeta`).

## v1.3.1
- Fixed black background box inside quantity/batch `FCGuiTextField` inputs by calling `setEnableBackgroundDrawing(false)` (`func_146185_a(false)`) and `setMaxStringLength(16)` matching `ae2fc` `GuiLevelMaintainer`.

## v1.3.0
- Added 5 distinct animated central-window block textures (`.png` sprite strips + `.png.mcmeta`) reflecting real-time operating states:
  - **Offline** (`advanced_requester_front.png`): dark screen with slow breathing red standby LED.
  - **Idle** (`advanced_requester_idle.png`): calm cyan-mint breathing core when online & stocked.
  - **Crafting** (`advanced_requester_crafting.png`): electric blue-cyan animated data bars + rising scanline while crafting/requesting.
  - **Exporting** (`advanced_requester_exporting.png`): golden-amber upward scrolling chevron while exporting to ME.
  - **Error** (`advanced_requester_error.png`): pulsing red alert border + `!` icon on `Error` / `CantCraft` / `NotFound`.
- Added automatic state priority aggregation (`Offline` / `Error > Exporting > Crafting > Idle`) and delta-only `ByteBuf` network sync in `TileAdvancedRequester`, triggering immediate client render updates via `BlockAdvancedRequester.getIcon`.

## v1.2.1
- Fixed `NoSuchMethodError: it.unimi.dsi.fastutil.ints.Int2ObjectMap.int2ObjectEntrySet()Ljava/util/Set;` crash when marking fluids/items in virtual phantom slots by removing faulty `fastutil` & `lwjgl` compile stubs and linking directly against real GTNH `it.unimi.dsi-fastutil-8.5.18.jar` and `lwjgl3ify-3.0.42.jar`.
- Upgraded NBT serialization/sync in `TileAdvancedRequester` and `PacketAdvancedRequester` to use AE2 `IAEStack.writeToNBTGeneric` / `IAEStack.fromNBTGeneric` (supporting Items, Fluids, Essentia, and all AE2 stack types, with backward-compatible fallback).
- Verified all 365 external bytecode references against 11 runtime JARs (28,386 classes) + live JVM `Int2ObjectOpenHashMap` runtime test.

## v1.2.0
- Fixed fluid marking in phantom slots by implementing `IVirtualSlotHolder.receiveSlotStacks` in `ContainerAdvancedRequester` and unwrapping `ItemFluidDrop` / `IAEFluidStack` in `TileAdvancedRequester.updateStack`.
- Ported `ae2fc` `TileLevelMaintainer.doWork()` dispatch logic 1:1 (CPU machine-job check, duplicate output prevention across all CPUs, generic `getMEMonitor(stackType)` for items/fluids, `isCraftable` via `getCraftingMultiPatterns`, skip level-emitter targets, round-robin `firstRequest` across all 50 slots).
- Redrew block textures matching the `Modernity-29x` AE2 resource pack style.

## v1.1.0
- Unified UI & interaction 1:1 with `ae2fc` ME Level Maintainer (`AEBaseGui`, `AEBaseContainer`, `VirtualMEPhantomSlot`, `FCGuiTextField`, `GuiFCImgButton`, `FCGuiLineField`) + `< 1/10 >` pagination.
- Removed AE2 storage component from the IV Assembler recipe.

## v1.0.0
- Initial standalone release of **Advanced ME Requester (`advancedmerequester:advanced_requester`)**.
