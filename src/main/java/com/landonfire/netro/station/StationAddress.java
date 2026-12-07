package com.landonfire.netro.station;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Un indirizzo di stazione = 5 colori (uno per riga della GUI: tappeto, lastra, scale, lana, cemento).
 * In memoria è un int[5] con l'indice del colore (0..15, ordine di {@link DyeColor#values()}),
 * su disco (JSON) è salvato con i nomi dei colori, così il file resta leggibile e stabile.
 */
public final class StationAddress {

    public static final int SIZE = 5;

    private StationAddress() {}

    public static boolean isValid(int[] address) {
        if (address == null || address.length != SIZE) return false;
        int max = DyeColor.values().length;
        for (int c : address) {
            if (c < 0 || c >= max) return false;
        }
        return true;
    }

    public static String[] toNames(int[] address) {
        DyeColor[] colors = DyeColor.values();
        String[] names = new String[SIZE];
        for (int i = 0; i < SIZE; i++) {
            names[i] = colors[address[i]].getName();
        }
        return names;
    }

    /** @return l'indirizzo come indici colore, oppure null se i nomi non sono validi. */
    public static int[] fromNames(String[] names) {
        if (names == null || names.length != SIZE) return null;
        DyeColor[] colors = DyeColor.values();
        int[] result = new int[SIZE];
        for (int i = 0; i < SIZE; i++) {
            result[i] = -1;
            for (int c = 0; c < colors.length; c++) {
                if (colors[c].getName().equals(names[i])) {
                    result[i] = c;
                    break;
                }
            }
            if (result[i] < 0) return null;
        }
        return result;
    }
    public static Item resolveItem(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            Identifier id = Identifier.parse(text.strip());
            if (!BuiltInRegistries.ITEM.containsKey(id)) return null;
            Item item = BuiltInRegistries.ITEM.getValue(id);
            return item == Items.AIR ? null : item;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static String itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
