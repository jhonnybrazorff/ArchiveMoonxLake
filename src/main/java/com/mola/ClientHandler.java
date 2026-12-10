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
    // elenco ordinato di estensioni ammesse (scritto una sola volta)
    private static final String[] ESTENSIONI = {"txt", "md", "csv"};

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }
    
    @Override
    public void run() {

        // aggiunto "Socket s = this.socket;" così chiude il socket in automatico alla
        // fine e nc termina!
        try (Socket s = this.socket;
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8),true);) {

            // presa la richiesta dal client;
            String req = in.readLine();

            // se il client chiude subito senza inviare nulla, lo trattiamo come richiesta vuota
            if (req == null) {
                req = "";
            }

            // stampa sulla console del server la riga ricevuta (Step 1)
            System.out.println("Richiesta ricevuta: [" + req + "]");

            gestisciRichiesta(req, out);

        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    private void gestisciRichiesta(String req, PrintWriter out) {
        // indica la directory documenti => al suo interno ci sono i file
        File cartella = new File("documenti");

        // 1. controllo richiesta vuota
        if (req.trim().isEmpty()) {
            out.println("ERR SYNTAX");
            out.println(); // riga vuota obbligatoria anche in caso di errore
            return;
        }

        String[] parti = req.trim().split("\\s+");

        // 2.controllo comando riconosciuto (deve essere LEGGI maiuscolo)
        if (!parti[0].equals("LEGGI")) {
            out.println("ERR UNKNOWNCMD");
            out.println();
            return;
        }

        // controllo per vedere se vengono presi parti sbagliate (numero argomenti != 2); 
        if (parti.length != 2) {
            out.println("ERR SYNTAX");
            out.println();
            return;
        }

        // preso parte che indica il nome file (senza estensione); 
        String nomeFile = parti[1];

        // 3. controllo nome valido (niente punti, spazi, / o \)
        if (!nomeValido(nomeFile)) {
            out.println("ERR SYNTAX");
            out.println();
            return;
        }

        // prova nell'ordine le estensioni dell'array e si ferma al primo file esistente
        File file = null;
        String estensioneTrovata = null;
        for (String est : ESTENSIONI) {
            File tentativo = new File(cartella, nomeFile + "." + est);
            if (tentativo.isFile()) {
                file = tentativo;
                estensioneTrovata = est; 
                break;
            }
        }

        if (file != null) {
            System.out.println(file.getAbsolutePath()); // per vedere che cosa rende momentaneamente
            try {
                // prendiamo tutte le righe di un file;
                List<String> righe = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);

                out.println("OK FILE");
                out.println("TYPE " + estensioneTrovata);
                out.println(); // riga vuota che separa lo stato dal contenuto

                // stampiamo tutte le righe di un file;
                for (String riga : righe) {
                    out.println(riga);
                }

                // Nessun "FINE": la chiusura del socket segna la fine della risposta
            } catch (IOException e) {
                // File presente, ma impossibile da aprire in lettura
                out.println("ERR READ");
                out.println();
            }
        } else {
            // File assente con nessuna delle estensioni ammesse
            out.println("ERR NOTFOUND");
            out.println();
        }
    }

    // metodo per controllare nome valido dei file in directory => documenti (niente punti, / o \)
    private boolean nomeValido(String nome) {
        if (nome.isEmpty() || nome.contains(".") || nome.contains("/") || nome.contains("\\")) {
            return false;
        }
        return true;
    }

}
