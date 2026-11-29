package net.azisaba.azipluginmessaging.velocity;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import net.azisaba.azipluginmessaging.api.Logger;
import net.azisaba.azipluginmessaging.api.protocol.Protocol;
import net.azisaba.azipluginmessaging.api.protocol.message.ServerboundMuteStateMessage;
import net.azisaba.azipluginmessaging.api.punishment.PunishmentType;
import net.azisaba.azipluginmessaging.velocity.entity.PlayerImpl;
import net.azisaba.azipluginmessaging.velocity.entity.SimplePlayerActor;
import net.azisaba.azipluginmessaging.velocity.server.ServerConnectionImpl;
import net.azisaba.spicyAzisaBan.punishment.Punishment;
import net.azisaba.spicyAzisaBan.util.Util;
import net.azisaba.spicyAzisaBan.velocity.events.VelocityPunishmentEvent;
import net.azisaba.spicyAzisaBan.velocity.events.VelocityPunishmentRemovedEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sends the mute state (SpicyAzisaBan) of players to the backend server they are connected to.
 * <ul>
 *     <li>when the encryption handshake with the server is completed (= right after joining/switching the server)</li>
 *     <li>when a mute punishment that targets the player is added or removed</li>
 * </ul>
 */
public final class MuteStateSync {
    private final ProxyServer server;
    private final Logger logger;
    /**
     * Server connections which completed the encryption handshake, keyed by player uuid.
     */
    private final Map<UUID, ServerConnection> readyConnections = new ConcurrentHashMap<>();
    /**
     * Single thread to keep the order of the packets for each player (the latest state must be sent last).
     */
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "AziPluginMessaging-MuteStateSync");
        t.setDaemon(true);
        return t;
    });

    public MuteStateSync(@NotNull ProxyServer server, @NotNull Logger logger) {
        this.server = server;
        this.logger = logger;
    }

    public void onEncryptionEstablished(@NotNull ServerConnectionImpl connection) {
        ServerConnection handle = connection.getHandle();
        readyConnections.put(handle.getPlayer().getUniqueId(), handle);
        sendAsync(handle.getPlayer(), false);
    }

    @Subscribe
    public void onPunishment(@NotNull VelocityPunishmentEvent e) {
        sendToTargets(e.getPunishment());
    }

    @Subscribe
    public void onPunishmentRemoved(@NotNull VelocityPunishmentRemovedEvent e) {
        sendToTargets(e.getPunishment());
    }

    @Subscribe
    public void onDisconnect(@NotNull DisconnectEvent e) {
        readyConnections.remove(e.getPlayer().getUniqueId());
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private void sendToTargets(@NotNull Punishment punishment) {
        if (!punishment.getType().isMute()) return;
        String target = punishment.getTarget();
        for (Player player : server.getAllPlayers()) {
            boolean matches = punishment.getType().isIPBased()
                    ? target.equals(getIPAddress(player))
                    : target.equals(player.getUniqueId().toString());
            if (matches) {
                sendAsync(player, true);
            }
        }
    }

    private void sendAsync(@NotNull Player player, boolean noCache) {
        executor.execute(() -> {
            try {
                send(player, noCache);
            } catch (Exception ex) {
                logger.warn("Failed to send mute state of " + player.getUsername(), ex);
            }
        });
    }

    private void send(@NotNull Player player, boolean noCache) {
        ServerConnection handle = readyConnections.get(player.getUniqueId());
        if (handle == null || !Objects.equals(player.getCurrentServer().orElse(null), handle)) {
            // the handshake with the current server is not completed yet; the state will be sent after the handshake
            return;
        }
        String serverName = handle.getServerInfo().getName();
        Punishment punishment = Punishment.Companion
                .canSpeak(player.getUniqueId(), getIPAddress(player), serverName, noCache, false)
                .complete();
        PlayerImpl apmPlayer = new PlayerImpl(player);
        ServerboundMuteStateMessage msg;
        if (punishment == null || isExempt(player, punishment, serverName)) {
            msg = ServerboundMuteStateMessage.notMuted(apmPlayer);
        } else {
            msg = ServerboundMuteStateMessage.muted(
                    apmPlayer,
                    punishment.getId(),
                    PunishmentType.valueOf(punishment.getType().name()),
                    punishment.getEnd().serializeAsLong());
        }
        // check again because the player may have switched the server while querying the database
        if (!Objects.equals(player.getCurrentServer().orElse(null), handle)) return;
        Protocol.S_MUTE_STATE.sendPacket(new ServerConnectionImpl(handle), msg);
    }

    private static boolean isExempt(@NotNull Player player, @NotNull Punishment punishment, @NotNull String serverName) {
        Boolean exempt = punishment.getType()
                .hasExemptPermission(new SimplePlayerActor(player.getUsername(), player.getUniqueId()), serverName, true)
                .complete();
        return Boolean.TRUE.equals(exempt);
    }

    private static @Nullable String getIPAddress(@NotNull Player player) {
        try {
            return Util.INSTANCE.reconstructIPAddress(Util.INSTANCE.getIPAddress(player.getRemoteAddress()));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
