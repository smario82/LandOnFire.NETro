package com.landonfire.netro.network;

import com.landonfire.netro.CustomRailsMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client -> server: un'azione fatta nella GUI della Station (quelle che richiedono testo o un id).
 * La selezione dei colori e il pulsante Conferma continuano a usare i "menu button" di vanilla.
 */
public record StationActionPayload(int containerId, int action, String uuid, String text) implements CustomPacketPayload {

    /** Il client chiede l'elenco aggiornato delle stazioni. */
    public static final int REFRESH = 0;
    /** uuid = stazione dalla lista: i suoi 5 colori diventano la selezione. */
    public static final int SELECT_STATION = 1;
    /** uuid = stazione, text = soprannome personale ("" per cancellarlo). */
    public static final int SET_NICKNAME = 2;
    /** text = nuovo nome pubblico di QUESTA stazione. */
    public static final int RENAME = 3;
    /** I 5 colori selezionati diventano l'indirizzo di QUESTA stazione. */
    public static final int SET_ADDRESS = 4;
    /** Prima configurazione: text = nome pubblico, i 5 colori selezionati = indirizzo. */
    public static final int REGISTER = 5;

    public static final int REGISTER_ROUTER = 6;

    public static final Type<StationActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CustomRailsMod.MOD_ID, "station_action"));

    public static final StreamCodec<FriendlyByteBuf, StationActionPayload> STREAM_CODEC =
            StreamCodec.ofMember(StationActionPayload::write, StationActionPayload::read);

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(action);
        buf.writeUtf(uuid, 36);
        buf.writeUtf(text, 512);
    }

    public static StationActionPayload read(FriendlyByteBuf buf) {
        return new StationActionPayload(buf.readVarInt(), buf.readVarInt(), buf.readUtf(36), buf.readUtf(512));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
