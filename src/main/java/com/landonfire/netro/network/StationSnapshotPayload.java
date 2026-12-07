package com.landonfire.netro.network;

import com.landonfire.netro.CustomRailsMod;
import com.landonfire.netro.station.StationSnapshot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: elenco stazioni e dati aggiornati per la GUI aperta. */
public record StationSnapshotPayload(int containerId, StationSnapshot snapshot) implements CustomPacketPayload {

    public static final Type<StationSnapshotPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CustomRailsMod.MOD_ID, "station_snapshot"));

    public static final StreamCodec<FriendlyByteBuf, StationSnapshotPayload> STREAM_CODEC =
            StreamCodec.ofMember(StationSnapshotPayload::write, StationSnapshotPayload::read);

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        snapshot.write(buf);
    }

    public static StationSnapshotPayload read(FriendlyByteBuf buf) {
        return new StationSnapshotPayload(buf.readVarInt(), StationSnapshot.read(buf));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
