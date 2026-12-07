package com.landonfire.netro.station;

import java.util.HashMap;
import java.util.Map;

/**
 * Una stazione nella banca dati centrale. Classe "dati puri" serializzata con Gson
 * nel file netro_stations.json (cartella del mondo). Gli id sono salvati come stringhe.
 */
public class StationRecord {
    /** UUID della stazione (lo stesso salvato nel block entity). */
    public String id;
    /** Nome pubblico, visibile a tutti i giocatori. */
    public String name = "";
    /** UUID e nome del giocatore che ha registrato la stazione. */
    public String owner = "";
    public String ownerName = "";
    /** Posizione del blocco (la dimensione non è salvata). */
    public int x, y, z;
    /** Indirizzo iniziale: 5 nomi di colore (vedi StationAddress). */
    public String[] address = new String[0];
    /** true = Router Station (solo operatori): l'indirizzo è fatto da 5 item qualsiasi. */
    public boolean router = false;
    /** Router Station: i 5 id degli item ("minecraft:diamond"...). Vuoto per le stazioni normali. */
    public String[] items = new String[0];
    /** Soprannomi personali: UUID giocatore -> nickname. */
    public Map<String, String> nicknames = new HashMap<>();
    /** Ultima scelta fatta a questa stazione: UUID giocatore -> 5 nomi di colore. */
    public Map<String, String[]> lastChoice = new HashMap<>();
    /** Dimensione: "O" overworld, "N" nether, "E" end, "?" altra, "" = sconosciuta (stazioni vecchie). */
    public String dim = "";
}
