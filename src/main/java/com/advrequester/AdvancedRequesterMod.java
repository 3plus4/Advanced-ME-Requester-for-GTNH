package com.advrequester;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;

@Mod(
    modid = AdvancedRequesterMod.MODID,
    name = AdvancedRequesterMod.NAME,
    version = AdvancedRequesterMod.VERSION,
    dependencies = "required-after:appliedenergistics2;required-after:ae2fc;after:gregtech"
)
public class AdvancedRequesterMod {

    public static final String MODID = "advancedmerequester";
    public static final String NAME = "Advanced ME Requester";
    public static final String VERSION = "1.3.1";

    @Mod.Instance(MODID)
    public static AdvancedRequesterMod instance;

    public static SimpleNetworkWrapper network;
    public static BlockAdvancedRequester blockAdvancedRequester;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        blockAdvancedRequester = new BlockAdvancedRequester();
        GameRegistry.registerBlock(blockAdvancedRequester, "advanced_requester");
        GameRegistry.registerTileEntity(TileAdvancedRequester.class, MODID + ":advanced_requester");

        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(PacketAdvancedRequester.ActionHandler.class, PacketAdvancedRequester.ActionMessage.class, 0, Side.SERVER);
        network.registerMessage(PacketAdvancedRequester.SyncHandler.class, PacketAdvancedRequester.SyncMessage.class, 1, Side.CLIENT);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new AdvancedRequesterGuiHandler());
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (Loader.isModLoaded("gregtech") && Loader.isModLoaded("ae2fc")) {
            AdvancedRequesterRecipes.registerRecipes();
        }
    }
}
