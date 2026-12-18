# Advanced ME Requester

Standalone Minecraft 1.7.10 / **GTNH 2.9.0** mod adding the **Advanced ME Requester (高级请求器)** — an IV-tier 50-slot (10 pages × 5) paginated ME Level Maintainer supporting both items and fluids over a single ME channel.

## Features
- **50 Request Slots (10 Pages × 5)** with `<` / `>` buttons and **mouse wheel** pagination.
- **Items & Fluids**: Left-click with an item to track items, `Shift + Left-click` with a fluid container (or left-click with an AE2FC Fluid Drop) to track fluids, right-click to clear.
- **Compact Number Input**: Supports `k`, `m`, `b` suffixes (e.g. `64k`, `1m`).
- **TPS-Friendly Scheduling**: Round-robin batch checking (5 slots per tick window) with full AE2 `ICraftingRequester` & `ILevelViewable` integration.
- **IV-Tier GT Assembler Recipe**: 4× ME Level Maintainer + 1× IV Machine Hull + 2× IV Circuit + 1× IV Emitter + 1× IV Sensor + 2× 16k ME Storage Component + 576 L Molten Soldering Alloy (1,920 EU/t, 20s, circuit 1).

## Build
Run `.\build.ps1` (requires JDK 17+ with `--release 8` and GTNH 2.9.0 mods/libraries).
