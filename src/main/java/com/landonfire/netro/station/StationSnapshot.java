package com.landonfire.netro.station;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Tutto ciò che la GUI della Station deve sapere, calcolato dal server per uno specifico giocatore.
 *
 * @param setup       true se la stazione non è ancora registrata (GUI di prima configurazione)
 * @param thisStation UUID di questa stazione (block entity)
 * @param canEdit     true se il giocatore può rinominare / cambiare indirizzo a QUESTA stazione
 * @param thisName    nome pubblico di questa stazione ("" se non ancora registrata)
 * @param thisOwner   nome del proprietario ("" se non registrata)
 * @param lastChoice  ultima scelta del giocatore a questa stazione (lunghezza 5, oppure 0 se nessuna)
 * @param entries     tutte le stazioni registrate, già ordinate
 */
public record StationSnapshot(boolean setup, UUID thisStation, boolean canEdit, boolean op, String thisName, String thisOwner,
                              int[] lastChoice, List<StationEntry> entries) {

    /** Stessa istantanea ma senza la lista (usata nei dati di apertura del menu, che hanno un limite di 32 KB). */
    public StationSnapshot header() {
        return new StationSnapshot(setup, thisStation, canEdit, op, thisName, thisOwner, lastChoice, List.of());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(setup);
        buf.writeUtf(thisStation.toString(), 36);
        buf.writeBoolean(canEdit);
        buf.writeBoolean(op);
        buf.writeUtf(thisName, 64);
        buf.writeUtf(thisOwner, 64);
        buf.writeVarInt(lastChoice.length);
        for (int c : lastChoice) {
            buf.writeVarInt(c);
        }
        buf.writeVarInt(entries.size());
        for (StationEntry e : entries) {
            e.write(buf);
        }
    }

    public static StationSnapshot read(FriendlyByteBuf buf) {
        boolean setup = buf.readBoolean();
        UUID thisStation = UUID.fromString(buf.readUtf(36));
        boolean canEdit = buf.readBoolean();
        boolean op = buf.readBoolean();
        String thisName = buf.readUtf(64);
        String thisOwner = buf.readUtf(64);
        int lastLen = buf.readVarInt();
        int[] last = new int[lastLen];
        for (int i = 0; i < lastLen; i++) {
            last[i] = buf.readVarInt();
        }
        int count = buf.readVarInt();
        List<StationEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(StationEntry.read(buf));
        }
        return new StationSnapshot(setup, thisStation, canEdit, op, thisName, thisOwner, last, entries);
    }
}
