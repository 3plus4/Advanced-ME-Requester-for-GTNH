package cpw.mods.fml.common.network.simpleimpl;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayerMP;
public class SimpleNetworkWrapper {
    public SimpleNetworkWrapper(String channelName) {}
    public <REQ extends IMessage, REPLY extends IMessage> void registerMessage(
            Class<? extends IMessageHandler<REQ, REPLY>> messageHandler, Class<REQ> requestMessageType, int discriminator, Side side) {}
    public void sendTo(IMessage message, EntityPlayerMP player) {}
    public void sendToServer(IMessage message) {}
}
