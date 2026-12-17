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
             PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

            String rigaRichiesta = in.readLine();
            System.out.println("Richiesta ricevuta: [" + (rigaRichiesta != null ? rigaRichiesta : "") + "]");

            try {
                Request request = Request.parse(rigaRichiesta);
                eseguiLeggi(request, out);

            } catch (RequestException e) {
                // Risposta standardizzata anche per gli errori di richiesta
                inviaRisposta(out, e.getCodice(), e.getFrase(), "text/plain; charset=utf-8", e.getMessaggioUtente());
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void eseguiLeggi(Request request, PrintWriter out) {
        File cartella = new File("documenti");
        String nomeFile = request.getNomeFile();

        File file = null;
        String contentTypeTrovato = null;

        for (String[] rigaTipo : TIPI) {
            String estensione = rigaTipo[0];
            String contentType = rigaTipo[1];

            File tentativo = new File(cartella, nomeFile + "." + estensione);
            if (tentativo.isFile()) {
                file = tentativo;
                contentTypeTrovato = contentType;
                break;
            }
        }

        if (file == null) {
            inviaRisposta(out, 404, "Not Found", "text/plain; charset=utf-8",
                    "Il file \"" + nomeFile + "\" non esiste.");
            return;
        }

        System.out.println(file.getAbsolutePath());
        try {
            byte[] dati = Files.readAllBytes(file.toPath());
            String contenuto = new String(dati, StandardCharsets.UTF_8);

            inviaRisposta(out, 200, "OK", contentTypeTrovato, contenuto);

        } catch (IOException e) {
            inviaRisposta(out, 500, "Internal Server Error", "text/plain; charset=utf-8",
                    "Errore interno durante la lettura del file \"" + nomeFile + "\".");
        }
    }

    // Metodo unico per inviare risposte complete (sia 200 OK sia errori 4xx/5xx)
    private void inviaRisposta(PrintWriter out, int codice, String frase, String tipoMime, String contenuto) {
        byte[] dati = contenuto.getBytes(StandardCharsets.UTF_8);

        out.println("ARCH/1.0 " + codice + " " + frase);
        out.println("Content-Type: " + tipoMime);
        out.println("Content-Length: " + dati.length);
        out.println(); // riga vuota che separa le intestazioni dal contenuto
        out.print(contenuto);
        out.flush();
    }

}
