package com.landonfire.netro.station;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** Vista di una stazione "per un giocatore" (nickname personale incluso), inviata al client. */
public record StationEntry(UUID id, String name, String nickname, int[] address, boolean router, String[] items,
                           int x, int y, int z, String dim, String ownerName) {

    public String displayName() {
        return nickname.isEmpty() ? name : nickname;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id.toString(), 36);
        buf.writeUtf(name, 64);
        buf.writeUtf(nickname, 64);
        for (int i = 0; i < StationAddress.SIZE; i++) {
            buf.writeVarInt(address[i]);
        }
        buf.writeBoolean(router);
        if (router) {
            for (int i = 0; i < StationAddress.SIZE; i++) buf.writeUtf(items[i], 100);
        }
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeUtf(dim, 4);
        buf.writeUtf(ownerName, 64);
    }

    public static StationEntry read(FriendlyByteBuf buf) {
        UUID id = UUID.fromString(buf.readUtf(36));
        String name = buf.readUtf(64);
        String nickname = buf.readUtf(64);
        int[] address = new int[StationAddress.SIZE];
        for (int i = 0; i < StationAddress.SIZE; i++) {
            address[i] = buf.readVarInt();
        }
        boolean router = buf.readBoolean();
        String[] items = new String[router ? StationAddress.SIZE : 0];
        for (int i = 0; i < items.length; i++) items[i] = buf.readUtf(100);
        int x = buf.readInt();
        int y = buf.readInt();
        int z = buf.readInt();
        String dim = buf.readUtf(4);
        String owner = buf.readUtf(64);
        return new StationEntry(id, name, nickname, address, router, items, x, y, z, dim, owner);
    }
}
