package net.azisaba.azipluginmessaging.api.protocol.handler;

import net.azisaba.azipluginmessaging.api.AziPluginMessagingProvider;
import net.azisaba.azipluginmessaging.api.protocol.message.ServerboundMuteStateMessage;
import net.azisaba.azipluginmessaging.api.server.PacketSender;
import org.jetbrains.annotations.NotNull;

import java.io.DataInputStream;
import java.io.IOException;

public class ServerboundMuteStatePacket implements ServerMessageHandler<ServerboundMuteStateMessage> {
    @Override
    public @NotNull ServerboundMuteStateMessage read(@NotNull DataInputStream in) throws IOException {
        return ServerboundMuteStateMessage.read(in);
    }

    @Override
    public void handle(@NotNull PacketSender sender, @NotNull ServerboundMuteStateMessage msg) {
        AziPluginMessagingProvider.get().getServer().handle(msg);
    }
}
