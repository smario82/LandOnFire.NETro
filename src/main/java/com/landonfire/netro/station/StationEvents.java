package com.landonfire.netro.station;

import com.landonfire.netro.CustomRailsMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/** Collega la banca dati delle stazioni al ciclo di vita del server. */
@EventBusSubscriber(modid = CustomRailsMod.MOD_ID)
public class StationEvents {

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        StationRegistry.load(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        StationRegistry.save();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        StationRegistry.unload();
    }
}
