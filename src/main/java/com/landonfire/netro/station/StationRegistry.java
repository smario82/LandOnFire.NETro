package com.landonfire.netro.station;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Banca dati centrale delle stazioni, condivisa da tutti i giocatori del mondo/server.
 * Persistita in <mondo>/netro_stations.json. Va usata SOLO dal thread del server.
 */
public final class StationRegistry {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "netro_stations.json";
    public static final int MAX_NAME = 32;
    public static final String ROUTER_PREFIX = "RS - ";

    private static final class Data {
        Map<String, StationRecord> stations = new LinkedHashMap<>();
    }

    private static Data data = new Data();
    private static Path file = null;

    private StationRegistry() {}

    // ------------------------------------------------------------------ ciclo di vita

    /** Cartella radice del mondo. Se cambia l'API in futuro, il punto da toccare è solo questo. */
    private static Path worldDir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT);
    }

    public static void load(MinecraftServer server) {
        file = worldDir(server).resolve(FILE_NAME);
        data = new Data();
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            Data loaded = GSON.fromJson(reader, Data.class);
            if (loaded != null && loaded.stations != null) {
                data = loaded;
            }
            LOGGER.info("[netro] {} stazioni caricate da {}", data.stations.size(), file);
        } catch (IOException | JsonParseException e) {
            LOGGER.error("[netro] Impossibile leggere {}: il file viene messo da parte come .corrupt", file, e);
            try {
                Files.move(file, file.resolveSibling(FILE_NAME + ".corrupt"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // niente da fare: al prossimo salvataggio verrà sovrascritto
            }
            data = new Data();
        }
    }

    public static void unload() {
        data = new Data();
        file = null;
    }

    public static void save() {
        if (file == null) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(FILE_NAME + ".tmp");
            Files.writeString(tmp, GSON.toJson(data));
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("[netro] Impossibile salvare {}", file, e);
        }
    }

    // ------------------------------------------------------------------ utilità

    public static String sanitize(String text) {
        if (text == null) return "";
        String s = text.replaceAll("\\p{Cntrl}", "").strip();
        if (s.length() > MAX_NAME) {
            s = s.substring(0, MAX_NAME).strip();
        }
        return s;
    }

    public static boolean isOp(ServerPlayer player) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(player.createCommandSourceStack());
    }

    public static boolean canEdit(ServerPlayer player, StationRecord record) {
        if (record.owner != null && record.owner.equals(player.getUUID().toString())) return true;
        return isOp(player);
    }

    // ------------------------------------------------------------------ accesso ai dati

    public static String dimensionCode(Level level) {
        if (level.dimension().equals(Level.OVERWORLD)) return "O";
        if (level.dimension().equals(Level.NETHER)) return "N";
        if (level.dimension().equals(Level.END)) return "E";
        return "?";
    }

    public static void ensureDimension(UUID id, Level level) {
        StationRecord r = get(id);
        if (r != null && (r.dim == null || r.dim.isEmpty())) {
            r.dim = dimensionCode(level);
            save();
        }
    }

    public static StationRecord get(UUID id) {
        return data.stations.get(id.toString());
    }

    public static boolean isRegistered(UUID id) {
        return data.stations.containsKey(id.toString());
    }

    public static void register(UUID id, String name, ServerPlayer owner, BlockPos pos, int[] address) {
        StationRecord r = new StationRecord();
        r.id = id.toString();
        r.name = sanitize(name);
        r.owner = owner.getUUID().toString();
        r.ownerName = owner.getName().getString();
        r.x = pos.getX();
        r.y = pos.getY();
        r.z = pos.getZ();
        r.dim = dimensionCode(owner.level());
        r.address = StationAddress.toNames(address);
        data.stations.put(r.id, r);
        save();
    }

    public static void registerRouter(UUID id, String name, ServerPlayer owner, BlockPos pos, String[] itemIds) {
        StationRecord r = new StationRecord();
        r.id = id.toString();
        r.name = sanitize(name);
        r.owner = owner.getUUID().toString();
        r.ownerName = owner.getName().getString();
        r.x = pos.getX(); r.y = pos.getY(); r.z = pos.getZ();
        r.dim = dimensionCode(owner.level());
        r.router = true;
        r.items = itemIds;
        data.stations.put(r.id, r);
        save();
    }

    public static void remove(UUID id) {
        if (data.stations.remove(id.toString()) != null) {
            save();
        }
    }

    public static boolean rename(UUID id, String name) {
        StationRecord r = get(id);
        String clean = sanitize(name);
        if (r == null || clean.isEmpty()) return false;
        r.name = clean;
        save();
        return true;
    }

    public static boolean setAddress(UUID id, int[] address) {
        StationRecord r = get(id);
        if (r == null || r.router || !StationAddress.isValid(address)) return false;
        r.address = StationAddress.toNames(address);
        save();
        return true;
    }

    /** Un testo vuoto cancella il soprannome. */
    public static void setNickname(UUID player, UUID station, String nickname) {
        StationRecord r = get(station);
        if (r == null) return;
        String clean = sanitize(nickname);
        if (clean.isEmpty()) {
            r.nicknames.remove(player.toString());
        } else {
            r.nicknames.put(player.toString(), clean);
        }
        save();
    }

    public static void setLastChoice(UUID player, UUID station, int[] address) {
        StationRecord r = get(station);
        if (r == null || !StationAddress.isValid(address)) return;
        r.lastChoice.put(player.toString(), StationAddress.toNames(address));
        save();
    }

    /** @return l'ultima scelta del giocatore a questa stazione, oppure un array vuoto. */
    public static int[] getLastChoice(UUID player, UUID station) {
        StationRecord r = get(station);
        if (r == null) return new int[0];
        int[] last = StationAddress.fromNames(r.lastChoice.get(player.toString()));
        return last == null ? new int[0] : last;
    }

    // ------------------------------------------------------------------ istantanea per la GUI

    public static StationSnapshot buildSnapshot(ServerPlayer player, UUID thisStation, boolean setup) {
        boolean op = isOp(player);
        String playerId = player.getUUID().toString();
        List<StationEntry> list = new ArrayList<>();
        for (StationRecord r : data.stations.values()) {
            if (r.id == null || (r.router && !op)) continue;   // le RS le vedono solo gli operatori
            int[] address;
            String[] items = new String[0];
            if (r.router) {
                if (r.items == null || r.items.length != StationAddress.SIZE) continue;
                address = new int[]{-1, -1, -1, -1, -1};
                items = r.items;
            } else {
                address = StationAddress.fromNames(r.address);
                if (address == null) continue;
            }
            UUID id;
            try {
                id = UUID.fromString(r.id);
            } catch (IllegalArgumentException e) {
                continue;
            }
            String nick = r.nicknames.getOrDefault(playerId, "");
            String shownName = r.router ? ROUTER_PREFIX + r.name : r.name;
            list.add(new StationEntry(id, shownName, nick, address, r.router, items, r.x, r.y, r.z,
                    r.dim == null ? "" : r.dim, r.ownerName == null ? "" : r.ownerName));
        }
        list.sort(Comparator.comparing(StationEntry::router)   // le RS in fondo
                .thenComparing((StationEntry e) -> e.displayName().toLowerCase(Locale.ROOT))
                .thenComparing(StationEntry::name));

        StationRecord self = get(thisStation);
        boolean canEdit = self != null && canEdit(player, self);
        String name = self == null ? "" : self.name;
        String owner = self == null || self.ownerName == null ? "" : self.ownerName;
        int[] last = getLastChoice(player.getUUID(), thisStation);
        return new StationSnapshot(setup, thisStation, canEdit, op, name, owner, last, list);
    }
}
