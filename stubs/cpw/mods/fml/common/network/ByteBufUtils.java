package cpw.mods.fml.common.network;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
public class ByteBufUtils {
    public static void writeItemStack(ByteBuf to, ItemStack stack) {}
    public static ItemStack readItemStack(ByteBuf from) { return null; }
    public static void writeTag(ByteBuf to, NBTTagCompound tag) {}
    public static NBTTagCompound readTag(ByteBuf from) { return null; }
}
