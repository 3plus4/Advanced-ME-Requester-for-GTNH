package cpw.mods.fml.common.registry;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
public class GameRegistry {
    public static Block registerBlock(Block block, String name) { return block; }
    public static void registerTileEntity(Class<? extends TileEntity> cls, String id) {}
    public static Block findBlock(String modId, String name) { return null; }
}
