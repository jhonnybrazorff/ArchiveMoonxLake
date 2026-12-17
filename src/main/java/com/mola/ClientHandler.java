package com.mola;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class ClientHandler implements Runnable {

    private final Socket socket;

    private static final String[][] TIPI = {
        {"txt", "text/plain; charset=utf-8"},
        {"md",  "text/markdown; charset=utf-8"},
        {"csv", "text/csv; charset=utf-8"},
    };

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (Socket s = this.socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), false)) {

            try {
                Request request = Request.parse(in);
                if (request == null) {
                    return; // Client disconnesso prima della riga vuota
                }

                // Tappa 7: Stampa User-Agent se presente
                String userAgent = request.getHeader("user-agent");
                if (userAgent != null) {
                    System.out.println("[Info] User-Agent: " + userAgent);
                }

                switch (request.getComando()) {
                    case "GET":
                        eseguiLettura(request, out, true);
                        break;
                    case "HEAD":
                        eseguiLettura(request, out, false);
                        break;
                    case "PUT":
                        eseguiPut(request, in, out);
                        break;
                }

            } catch (RequestException e) {
                inviaRisposta(out, e.getCodice(), e.getFrase(), "text/plain; charset=utf-8", e.getMessaggioUtente(), true);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Gestisce sia GET (inviaCorpo = true) sia HEAD (inviaCorpo = false)
    private void eseguiLettura(Request request, PrintWriter out, boolean inviaCorpo) {
        File cartella = new File("documenti");
        String percorso = request.getPercorsoRelativo();
        String acceptHeader = request.getHeader("accept");

        // 1. Verifichiamo se esiste almeno un file con quel nome (qualsiasi estensione)
        File primoFileEsistente = null;
        String primoMimeEsistente = null;

        for (String[] rigaTipo : TIPI) {
            File f = new File(cartella, percorso + "." + rigaTipo[0]);
            if (f.isFile()) {
                primoFileEsistente = f;
                primoMimeEsistente = rigaTipo[1];
                break;
            }
        }

        if (primoFileEsistente == null) {
            inviaRisposta(out, 404, "Not Found", "text/plain; charset=utf-8",
                    "La risorsa \"" + percorso + "\" non esiste.", inviaCorpo);
            return;
        }

        // 2. Negoziazione del tipo tramite intestazione Accept (Tappa 7)
        File fileScelto = null;
        String mimeScelto = null;

        if (acceptHeader == null || acceptHeader.isEmpty()) {
            fileScelto = primoFileEsistente;
            mimeScelto = primoMimeEsistente;
        } else {
            String[] partiAccept = acceptHeader.split(",");
            List<String> tipiRichiesti = new ArrayList<>();
            boolean accettaTutto = false;

            for (String p : partiAccept) {
                String tipoPulito = p.split(";")[0].trim().toLowerCase();
                if (tipoPulito.equals("*/*")) {
                    accettaTutto = true;
                } else if (!tipoPulito.isEmpty()) {
                    tipiRichiesti.add(tipoPulito);
                }
            }

            if (accettaTutto) {
                fileScelto = primoFileEsistente;
                mimeScelto = primoMimeEsistente;
            } else {
                for (String richiesto : tipiRichiesti) {
                    for (String[] rigaTipo : TIPI) {
                        String mimeBase = rigaTipo[1].split(";")[0].trim().toLowerCase();
                        if (mimeBase.equals(richiesto)) {
                            File tentativo = new File(cartella, percorso + "." + rigaTipo[0]);
                            if (tentativo.isFile()) {
                                fileScelto = tentativo;
                                mimeScelto = rigaTipo[1];
                                break;
                            }
                        }
                    }
                    if (fileScelto != null) break;
                }
            }
        }

        if (fileScelto == null) {
            inviaRisposta(out, 406, "Not Acceptable", "text/plain; charset=utf-8",
                    "Nessun formato disponibile soddisfa l'intestazione Accept.", inviaCorpo);
            return;
        }

        try {
            byte[] dati = Files.readAllBytes(fileScelto.toPath());
            String contenuto = new String(dati, StandardCharsets.UTF_8);
            inviaRisposta(out, 200, "OK", mimeScelto, contenuto, inviaCorpo);
        } catch (IOException e) {
            inviaRisposta(out, 500, "Internal Server Error", "text/plain; charset=utf-8",
                    "Errore interno durante la lettura del file.", inviaCorpo);
        }
    }

    // Gestisce PUT (Tappa 10)
    private void eseguiPut(Request request, BufferedReader in, PrintWriter out) throws IOException, RequestException {
        String contentLengthStr = request.getHeader("content-length");
        if (contentLengthStr == null) {
            throw new RequestException(411, "Length Required", "Intestazione Content-Length mancante.");
        }

        int lunghezza;
        try {
            lunghezza = Integer.parseInt(contentLengthStr);
            if (lunghezza < 0) {
                throw new RequestException(400, "Bad Request", "Content-Length negativo.");
            }
        } catch (NumberFormatException e) {
            throw new RequestException(400, "Bad Request", "Content-Length non numerico.");
        }

        String contentType = request.getHeader("content-type");
        if (contentType == null || contentType.isEmpty()) {
            throw new RequestException(400, "Bad Request", "Intestazione Content-Type mancante.");
        }

        // Ricerca estensione dalla tabella TIPI confrontando solo la parte prima di ';'
        String mimeRichiesto = contentType.split(";")[0].trim().toLowerCase();
        String estensione = null;
        for (String[] rigaTipo : TIPI) {
            String mimeTabella = rigaTipo[1].split(";")[0].trim().toLowerCase();
            if (mimeTabella.equals(mimeRichiesto)) {
                estensione = rigaTipo[0];
                break;
            }
        }

        if (estensione == null) {
            throw new RequestException(415, "Unsupported Media Type", "Tipo MIME non supportato: " + mimeRichiesto);
        }

        // Lettura esatta dei byte del corpo
        StringBuilder corpo = new StringBuilder();
        int byteLetti = 0;
        while (byteLetti < lunghezza) {
            int c = in.read();
            if (c == -1) {
                break;
            }
            corpo.append((char) c);
            byteLetti += String.valueOf((char) c).getBytes(StandardCharsets.UTF_8).length;
        }

        if (byteLetti < lunghezza) {
            throw new RequestException(400, "Bad Request", "Contenuto più corto di quanto dichiarato in Content-Length.");
        }

        File fileDestinazione = new File("documenti", request.getPercorsoRelativo() + "." + estensione);
        File cartellaPadre = fileDestinazione.getParentFile();

        if (cartellaPadre != null && !cartellaPadre.isDirectory()) {
            throw new RequestException(404, "Not Found", "La cartella di destinazione non esiste.");
        }

        boolean esistevaGia = fileDestinazione.exists();
        Files.write(fileDestinazione.toPath(), corpo.toString().getBytes(StandardCharsets.UTF_8));

        if (esistevaGia) {
            inviaRisposta(out, 200, "OK", "text/plain; charset=utf-8", "File aggiornato.", true);
        } else {
            inviaRisposta(out, 201, "Created", "text/plain; charset=utf-8", "File creato.", true);
        }
    }

    private void inviaRiga(PrintWriter out, String riga) {
        out.print(riga + "\r\n");
    }

    private void inviaRisposta(PrintWriter out, int codice, String frase, String tipoMime, String contenuto, boolean inviaCorpo) {
        // Registro del server: stampa il codice di stato della risposta (Tappa 7)
        System.out.println("-> Risposta: " + codice + " " + frase + "\n");

        byte[] dati = contenuto.getBytes(StandardCharsets.UTF_8);

        inviaRiga(out, "HTTP/1.0 " + codice + " " + frase);
        inviaRiga(out, "Content-Type: " + tipoMime);
        inviaRiga(out, "Content-Length: " + dati.length);
        inviaRiga(out, "Connection: close");
        inviaRiga(out, ""); // Riga vuota

        if (inviaCorpo) {
            out.print(contenuto);
        }
        out.flush();
    }
}
