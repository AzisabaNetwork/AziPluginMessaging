package net.azisaba.azipluginmessaging.spigot.event;

import net.azisaba.azipluginmessaging.api.protocol.message.ServerboundMuteStateMessage;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Called when the proxy sends the mute state of a player connected to this server.
 * <p>This event is sent after the encryption handshake (shortly after the player joins the server), and whenever the
 * mute state of the player may have changed (punished, unpunished).
 */
public class MuteStateReceivedEvent extends Event {
    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final ServerboundMuteStateMessage msg;

    public MuteStateReceivedEvent(@NotNull ServerboundMuteStateMessage msg) {
        this.msg = msg;
    }

    @NotNull
    public ServerboundMuteStateMessage getMsg() {
        return msg;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    @SuppressWarnings("unused") // used by spigot
    @Contract(pure = true)
    @NotNull
    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
