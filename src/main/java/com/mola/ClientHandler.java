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
import java.util.List;

public class ClientHandler implements Runnable {

    private final Socket socket;

    // Tabella ordinata che associa estensione e relativo Content-Type (Tappa 3)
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
                // Parsing e validazione delegati alla classe Request
                Request request = Request.parse(rigaRichiesta);
                eseguiLeggi(request, out);

            } catch (RequestException e) {
                // Qualsiasi errore di sintassi o comando sconosciuto finisce qui
                out.println(e.getCodiceErrore());
                out.println(); // riga vuota obbligatoria anche in caso di errore
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void eseguiLeggi(Request request, PrintWriter out) {
        File cartella = new File("documenti");
        String nomeFile = request.getNomeFile();

        // Prova nell'ordine le estensioni della tabella TIPI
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
            out.println("ERR NOTFOUND");
            out.println();
            return;
        }

        System.out.println(file.getAbsolutePath());
        try {
            List<String> righe = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);

            out.println("OK FILE");
            out.println("Content-Type: " + contentTypeTrovato);
            out.println(); // riga vuota che separa le intestazioni dal contenuto

            for (String riga : righe) {
                out.println(riga);
            }

        } catch (IOException e) {
            out.println("ERR READ");
            out.println();
        }
    }
}
