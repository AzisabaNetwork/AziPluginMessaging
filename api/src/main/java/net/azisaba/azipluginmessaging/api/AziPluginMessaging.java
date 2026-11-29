package net.azisaba.azipluginmessaging.api;

import net.azisaba.azipluginmessaging.api.entity.Player;
import net.azisaba.azipluginmessaging.api.entity.PlayerAdapter;
import net.azisaba.azipluginmessaging.api.protocol.PacketQueue;
import net.azisaba.azipluginmessaging.api.protocol.message.ProxyboundPunishMessage;
import net.azisaba.azipluginmessaging.api.protocol.message.ServerboundCheckRankExpirationMessage;
import net.azisaba.azipluginmessaging.api.protocol.message.ServerboundMuteStateMessage;
import net.azisaba.azipluginmessaging.api.server.PacketSender;
import net.azisaba.azipluginmessaging.api.server.ServerConnection;
import net.azisaba.azipluginmessaging.api.util.SQLThrowableConsumer;
import net.azisaba.azipluginmessaging.api.util.SQLThrowableFunction;
import net.azisaba.azipluginmessaging.api.yaml.YamlObject;
import org.intellij.lang.annotations.Language;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.sql.PreparedStatement;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public interface AziPluginMessaging {
    /**
     * Returns the logger instance.
     * @return the logger
     */
    @NotNull
    Logger getLogger();

    /**
     * Returns the proxy instance.
     * @throws IllegalStateException if the current environment is not a proxy (running minecraft server and such).
     * @return the proxy instance
     */
    @NotNull
    Proxy getProxy();

    /**
     * Returns the single server instance.
     * @throws IllegalStateException if the current environment is not a server (running proxy and such).
     * @return the single server instance
     */
    @NotNull
    Server getServer();

    @NotNull
    Optional<Player> getPlayer(@NotNull UUID uuid);

    /**
     * Returns the player adapter for class.
     * <p>Generally, class should be one of these (depending on the environment):
     * <ul>
     *     <li>org.bukkit.entity.Player</li>
     *     <li>com.velocitypowered.api.proxy.Player</li>
     * </ul>
     * @param clazz the platform dependent player class
     * @return the player adapter
     * @param <T> the player class
     */
    <T> PlayerAdapter<T> getPlayerAdapter(@NotNull Class<T> clazz);

    /**
     * Returns the packet queue.
     * @return the packet queue
     */
    @NotNull
    PacketQueue getPacketQueue();

    /**
     * Returns the environment which the plugin is running.
     * @return the environment
     */
    @NotNull
    EnvironmentType getEnvironmentType();

    interface Proxy {
        @ApiStatus.Internal
        default void loadConfig(@NotNull YamlObject obj) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }

        @Contract
        default @NotNull CompletableFuture<Void> runPreparedStatement(@Language("SQL") @NotNull String sql, @NotNull SQLThrowableConsumer<PreparedStatement> action) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }

        @Contract
        default @NotNull <T> CompletableFuture<T> getPreparedStatement(@Language("SQL") @NotNull String sql, @NotNull SQLThrowableFunction<PreparedStatement, T> action) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }

        @Contract
        default void checkRankAsync(@NotNull UUID uuid) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }

        default void handle(@NotNull ProxyboundPunishMessage msg) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }

        /**
         * Called when the encryption handshake with the backend server is completed, and the proxy is now able to
         * send packets to the server.
         * @param sender the connection to the server
         */
        @ApiStatus.Internal
        default void onEncryptionEstablished(@NotNull PacketSender sender) {
        }

        /**
         * Adds a listener which is called when the encryption handshake with the backend server is completed
         * (that is, shortly after the player joins or switches to the server). The connection passed to the listener
         * can be used to send serverbound packets (e.g. {@code Protocol.S_MUTE_STATE.sendPacket(connection, msg)})
         * while the player is connected to the server.
         * <p>The listener may be called from any thread; do not block it.
         * @param listener the listener
         */
        default void addEncryptionEstablishedListener(@NotNull Consumer<@NotNull ServerConnection> listener) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }
    }

    interface Server {
        /**
         * Returns the static packet sender instance.
         * @return the packet sender
         */
        @NotNull
        default PacketSender getPacketSender() {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }

        @ApiStatus.Internal
        default void handle(@NotNull ServerboundCheckRankExpirationMessage msg) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }

        @ApiStatus.Internal
        default void handle(@NotNull ServerboundMuteStateMessage msg) {
            throw new UnsupportedOperationException("Unsupported in current environment.");
        }
    }
}
