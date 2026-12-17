package com.mola;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class Request {

    private final String comando;
    private final String percorsoRelativo;
    private final String versione;
    private final Map<String, String> headers;

    private Request(String comando, String percorsoRelativo, String versione, Map<String, String> headers) {
        this.comando = comando;
        this.percorsoRelativo = percorsoRelativo;
        this.versione = versione;
        this.headers = headers;
    }

    public static Request parse(BufferedReader in) throws IOException, RequestException {
        String rigaRichiesta = in.readLine();
        if (rigaRichiesta == null) {
            return null; // Connessione chiusa prima di inviare dati
        }

        // Registro del server (Tappa 7)
        System.out.println(rigaRichiesta);

        // Lettura intestazioni fino alla riga vuota (Tappa 7)
        Map<String, String> headers = new HashMap<>();
        String linea;
        boolean rigaVuotaTrovata = false;
        boolean erroreSintassiHeader = false;

        while ((linea = in.readLine()) != null) {
            System.out.println(linea); // Registro del server
            if (linea.isEmpty()) {
                rigaVuotaTrovata = true;
                break;
            }
            int idx = linea.indexOf(':');
            if (idx <= 0) {
                erroreSintassiHeader = true;
            } else {
                String chiave = linea.substring(0, idx).trim().toLowerCase();
                String valore = linea.substring(idx + 1).trim();
                headers.put(chiave, valore);
            }
        }

        // Se la connessione si chiude prima della riga vuota, abbandona senza rispondere
        if (!rigaVuotaTrovata) {
            return null;
        }

        if (erroreSintassiHeader) {
            throw new RequestException(400, "Bad Request", "Intestazione malformata (manca ':').");
        }

        if (rigaRichiesta.trim().isEmpty()) {
            throw new RequestException(400, "Bad Request", "Riga di richiesta vuota.");
        }

        String[] parti = rigaRichiesta.trim().split("\\s+");
        if (parti.length != 3) {
            throw new RequestException(400, "Bad Request", "Sintassi errata: <COMANDO> /<risorsa> HTTP/1.1");
        }

        String comando = parti[0];
        String risorsa = parti[1];
        String versione = parti[2];

        // Controllo versione HTTP (Tappa 8)
        if (!versione.startsWith("HTTP/")) {
            throw new RequestException(400, "Bad Request", "Formato versione non valido (atteso HTTP/...).");
        }
        if (!versione.equals("HTTP/1.0") && !versione.equals("HTTP/1.1")) {
            throw new RequestException(505, "Version Not Supported", "Versione " + versione + " non supportata.");
        }

        // Controllo comandi supportati (Tappe 8 e 10)
        if (!comando.equals("GET") && !comando.equals("HEAD") && !comando.equals("PUT")) {
            throw new RequestException(501, "Not Implemented", "Comando " + comando + " non supportato.");
        }

        // Controllo percorso e sottocartelle (Tappa 9)
        if (!risorsa.startsWith("/")) {
            throw new RequestException(400, "Bad Request", "La risorsa deve iniziare con '/'.");
        }

        String[] segmenti = risorsa.split("/", -1);
        if (segmenti.length < 2) {
            throw new RequestException(400, "Bad Request", "Percorso non valido.");
        }
        for (int i = 1; i < segmenti.length; i++) {
            String seg = segmenti[i];
            if (seg.isEmpty() || seg.contains(".") || seg.contains("\\")) {
                throw new RequestException(400, "Bad Request", "Segmento non valido nel percorso: " + risorsa);
            }
        }

        String percorsoRelativo = risorsa.substring(1); // es. "avvisi/gita"
        return new Request(comando, percorsoRelativo, versione, headers);
    }

    public String getComando() {
        return comando;
    }

    public String getPercorsoRelativo() {
        return percorsoRelativo;
    }

    public String getVersione() {
        return versione;
    }

    public String getHeader(String nome) {
        return headers.get(nome.toLowerCase());
    }
}
