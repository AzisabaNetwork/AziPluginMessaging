package net.azisaba.azipluginmessaging.test;

import net.azisaba.azipluginmessaging.api.entity.SimplePlayer;
import net.azisaba.azipluginmessaging.api.protocol.message.ServerboundMuteStateMessage;
import net.azisaba.azipluginmessaging.api.punishment.PunishmentType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MuteStateMessageTest {
    // RSA-2048 with PKCS#1 v1.5 padding can encrypt at most 245 bytes, and the packet id takes 1 byte
    private static final int MAX_PAYLOAD = 245 - 1;

    private static byte[] write(ServerboundMuteStateMessage msg) throws IOException {
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        msg.write(new DataOutputStream(bout));
        return bout.toByteArray();
    }

    private static ServerboundMuteStateMessage read(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        ServerboundMuteStateMessage msg = ServerboundMuteStateMessage.read(in);
        assertEquals(0, in.available());
        return msg;
    }

    @Test
    public void roundTripMuted() throws IOException {
        UUID uuid = UUID.randomUUID();
        byte[] bytes = write(ServerboundMuteStateMessage.muted(new SimplePlayer(uuid, "abcdefghijklmnop"), Long.MAX_VALUE, PunishmentType.TEMP_IP_MUTE, 1234L));
        assertTrue(bytes.length <= MAX_PAYLOAD, "payload too large: " + bytes.length);
        ServerboundMuteStateMessage msg = read(bytes);
        assertEquals(uuid, msg.getPlayer().getUniqueId());
        assertTrue(msg.isMuted());
        assertEquals(Long.MAX_VALUE, msg.getPunishmentId());
        assertEquals(PunishmentType.TEMP_IP_MUTE, msg.getType());
        assertEquals(1234L, msg.getExpiresAt());
        assertTrue(msg.isMutedAt(1233L));
        assertFalse(msg.isMutedAt(1234L));
    }

    @Test
    public void roundTripPermanent() throws IOException {
        ServerboundMuteStateMessage msg = read(write(ServerboundMuteStateMessage.muted(new SimplePlayer(UUID.randomUUID(), null), 1L, PunishmentType.MUTE, ServerboundMuteStateMessage.NEVER_EXPIRES)));
        assertTrue(msg.isMutedAt(Long.MAX_VALUE));
    }

    @Test
    public void roundTripNotMuted() throws IOException {
        ServerboundMuteStateMessage msg = read(write(ServerboundMuteStateMessage.notMuted(new SimplePlayer(UUID.randomUUID(), "player"))));
        assertFalse(msg.isMuted());
        assertFalse(msg.isMutedAt(0L));
        assertNull(msg.getType());
    }
}
