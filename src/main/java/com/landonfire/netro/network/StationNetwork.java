package com.landonfire.netro.network;

import com.landonfire.netro.menu.StationMenu;
import com.landonfire.netro.station.StationRegistry;
import com.landonfire.netro.station.StationSnapshot;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registrazione dei payload della Station e piccoli helper di invio. */
public final class StationNetwork {

    private StationNetwork() {}

    /** Listener dell'event bus del mod (vedi costruttore di CustomRailsMod). */
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(StationActionPayload.TYPE, StationActionPayload.STREAM_CODEC, StationNetwork::handleAction);
        registrar.playToClient(StationSnapshotPayload.TYPE, StationSnapshotPayload.STREAM_CODEC, StationNetwork::handleSnapshot);
    }

    // ---------------------------------------------------------------- server

    private static void handleAction(StationActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof StationMenu menu
                    && menu.containerId == payload.containerId()) {
                menu.handleAction(player, payload);
            }
        });
    }

    /** Invia al giocatore l'istantanea aggiornata per il menu che ha aperto. */
    public static void sendSnapshot(ServerPlayer player, StationMenu menu) {
        StationSnapshot snapshot = StationRegistry.buildSnapshot(player, menu.getStationId(), menu.isSetup());
        player.connection.send(new ClientboundCustomPayloadPacket(new StationSnapshotPayload(menu.containerId, snapshot)));
    }

    /** Aggiorna la GUI di tutti i giocatori che hanno una Station aperta (es. dopo un rinomina). */
    public static void refreshOpenMenus(MinecraftServer server) {
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other.containerMenu instanceof StationMenu menu) {
                sendSnapshot(other, menu);
            }
        }
    }

    // ---------------------------------------------------------------- client

    private static void handleSnapshot(StationSnapshotPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof StationMenu menu
                    && menu.containerId == payload.containerId()) {
                menu.applySnapshot(payload.snapshot());
            }
        });
    }
}
