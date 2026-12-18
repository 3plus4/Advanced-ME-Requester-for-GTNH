package com.advrequester;

import appeng.api.AEApi;
import com.google.common.base.Optional;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

public final class AdvancedRequesterRecipes {

    private AdvancedRequesterRecipes() {}

    public static void registerRecipes() {
        Block lvlMaintainer = GameRegistry.findBlock("ae2fc", "level_maintainer");
        if (lvlMaintainer == null || AdvancedRequesterMod.blockAdvancedRequester == null) {
            return;
        }
        Optional<ItemStack> cellOpt = AEApi.instance().definitions().materials().cell16kPart().maybeStack(2);
        ItemStack cellPart = cellOpt.isPresent() ? cellOpt.get() : null;
        ItemStack ivCircuit = GTOreDictUnificator.get(OrePrefixes.circuit, Materials.IV, 2L);
        if (cellPart == null || ivCircuit == null) {
            return;
        }

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(lvlMaintainer, 4),
                ItemList.Hull_IV.get(1L),
                ivCircuit,
                ItemList.Emitter_IV.get(1L),
                ItemList.Sensor_IV.get(1L),
                cellPart
            )
            .circuit(1)
            .fluidInputs(Materials.SolderingAlloy.getMolten(576L))
            .itemOutputs(new ItemStack(AdvancedRequesterMod.blockAdvancedRequester, 1))
            .duration(400)
            .eut(1920)
            .addTo(RecipeMaps.assemblerRecipes);
    }
}
