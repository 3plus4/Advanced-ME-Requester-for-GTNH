# Changelog

## v1.2.0
- Fixed fluid marking in phantom slots by implementing `IVirtualSlotHolder.receiveSlotStacks` in `ContainerAdvancedRequester` and unwrapping `ItemFluidDrop` / `IAEFluidStack` in `TileAdvancedRequester.updateStack`.
- Ported `ae2fc` `TileLevelMaintainer.doWork()` dispatch logic 1:1 (CPU machine-job check, duplicate output prevention across all CPUs, generic `getMEMonitor(stackType)` for items/fluids, `isCraftable` via `getCraftingMultiPatterns`, skip level-emitter targets, round-robin `firstRequest` across all 50 slots).
- Redrew block textures matching the `Modernity-29x` AE2 resource pack style.

## v1.1.0
- Unified UI & interaction 1:1 with `ae2fc` ME Level Maintainer (`AEBaseGui`, `AEBaseContainer`, `VirtualMEPhantomSlot`, `FCGuiTextField`, `GuiFCImgButton`, `FCGuiLineField`) + `< 1/10 >` pagination.
- Removed AE2 storage component from the IV Assembler recipe.

## v1.0.0
- Initial standalone release of **Advanced ME Requester (`advancedmerequester:advanced_requester`)**.
