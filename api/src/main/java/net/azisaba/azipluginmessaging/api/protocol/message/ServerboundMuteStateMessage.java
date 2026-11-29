package net.azisaba.azipluginmessaging.api.protocol.message;

import net.azisaba.azipluginmessaging.api.entity.Player;
import net.azisaba.azipluginmessaging.api.entity.SimplePlayer;
import net.azisaba.azipluginmessaging.api.punishment.PunishmentType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Objects;

/**
 * Notifies the backend server of the mute state of a player on that server.
 * <p>The proxy has already resolved the server/group scope and the exempt permission, so the backend only needs to
 * check {@link #isMutedAt(long)}.
 * <p>Note: the whole packet must fit in a single RSA block (245 bytes), so keep the payload small.
 */
public class ServerboundMuteStateMessage extends PlayerMessage {
    /**
     * Value of {@link #getExpiresAt()} for permanent mutes.
     */
    public static final long NEVER_EXPIRES = -1L;

    private final boolean muted;
    private final long punishmentId;
    private final PunishmentType type;
    private final long expiresAt;

    private ServerboundMuteStateMessage(@NotNull Player player, boolean muted, long punishmentId, @Nullable PunishmentType type, long expiresAt) {
        super(player);
        this.muted = muted;
        this.punishmentId = punishmentId;
        this.type = type;
        this.expiresAt = expiresAt;
    }

    @Contract("_ -> new")
    public static @NotNull ServerboundMuteStateMessage notMuted(@NotNull Player player) {
        return new ServerboundMuteStateMessage(player, false, 0L, null, 0L);
    }

    /**
     * @param player the muted player
     * @param punishmentId the id of the punishment (SpicyAzisaBan)
     * @param type the type of the punishment; must be one of the mute types
     * @param expiresAt epoch millis when the mute expires, or {@link #NEVER_EXPIRES}
     */
    @Contract("_, _, _, _ -> new")
    public static @NotNull ServerboundMuteStateMessage muted(@NotNull Player player, long punishmentId, @NotNull PunishmentType type, long expiresAt) {
        return new ServerboundMuteStateMessage(player, true, punishmentId, Objects.requireNonNull(type, "type"), expiresAt);
    }

    /**
     * Returns whether the player was muted when the proxy sent this message. Use {@link #isMutedAt(long)} to account
     * for the expiration.
     */
    public boolean isMuted() {
        return muted;
    }

    public boolean isMutedAt(long epochMillis) {
        return muted && (expiresAt == NEVER_EXPIRES || epochMillis < expiresAt);
    }

    /**
     * Returns the punishment id, or 0 if not muted.
     */
    public long getPunishmentId() {
        return punishmentId;
    }

    /**
     * Returns the punishment type, or null if not muted.
     */
    public @Nullable PunishmentType getType() {
        return type;
    }

    /**
     * Returns epoch millis when the mute expires, {@link #NEVER_EXPIRES} if permanent, or 0 if not muted.
     */
    public long getExpiresAt() {
        return expiresAt;
    }

    @Override
    public void write(@NotNull DataOutputStream out) throws IOException {
        super.write(out);
        out.writeBoolean(muted);
        if (muted) {
            out.writeLong(punishmentId);
            out.writeUTF(type.name());
            out.writeLong(expiresAt);
        }
    }

    public static @NotNull ServerboundMuteStateMessage read(@NotNull DataInputStream in) throws IOException {
        Player player = SimplePlayer.read(in);
        if (!in.readBoolean()) {
            return notMuted(player);
        }
        long punishmentId = in.readLong();
        PunishmentType type = PunishmentType.valueOf(in.readUTF());
        long expiresAt = in.readLong();
        return muted(player, punishmentId, type, expiresAt);
    }

    @Override
    public String toString() {
        return "ServerboundMuteStateMessage{" +
                "player=" + player +
                ", muted=" + muted +
                ", punishmentId=" + punishmentId +
                ", type=" + type +
                ", expiresAt=" + expiresAt +
                '}';
    }
}
