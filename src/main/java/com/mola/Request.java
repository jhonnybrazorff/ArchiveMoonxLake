package com.mola;

public class Request {

    private final String comando;
    private final String nomeFile;

    private Request(String comando, String nomeFile) {
        this.comando = comando;
        this.nomeFile = nomeFile;
    }

    public static Request parse(String rigaRichiesta) throws RequestException {
        // 1. Controllo richiesta nulla o vuota
        if (rigaRichiesta == null || rigaRichiesta.trim().isEmpty()) {
            throw new RequestException(400, "Bad Request", "Richiesta vuota o non valida.");
        }

        String[] parti = rigaRichiesta.trim().split("\\s+");

        // 2. Controllo comando riconosciuto (deve essere LEGGI maiuscolo)
        if (!parti[0].equals("LEGGI")) {
            throw new RequestException(501, "Not Implemented", "Comando \"" + parti[0] + "\" non supportato.");
        }

        // 3. Controllo numero argomenti
        if (parti.length != 2) {
            throw new RequestException(400, "Bad Request", "Sintassi errata: usare LEGGI <nome_file>.");
        }

        String nomeFile = parti[1];

        // 4. Controllo nome valido (niente punti, / o \)
        if (!nomeValido(nomeFile)) {
            throw new RequestException(400, "Bad Request", "Nome file \"" + nomeFile + "\" non valido.");
        }

        return new Request(parti[0], nomeFile);
    }

    private static boolean nomeValido(String nome) {
        return !nome.isEmpty()
                && !nome.contains(".")
                && !nome.contains("/")
                && !nome.contains("\\");
    }

    public String getComando() {
        return comando;
    }

    public String getNomeFile() {
        return nomeFile;
    }
}
