package com.mola;

public class Request {

    private final String comando;
    private final String nomeFile;
    private final String versione;

    private Request(String comando, String nomeFile, String versione) {
        this.comando = comando;
        this.nomeFile = nomeFile;
        this.versione = versione;
    }

    public static Request parse(String rigaRichiesta) throws RequestException {
        // Controllo richiesta nulla o vuota
        if (rigaRichiesta == null || rigaRichiesta.trim().isEmpty()) {
            throw new RequestException(400, "Bad Request", "Richiesta vuota o non valida.");
        }

        String[] parti = rigaRichiesta.trim().split("\\s+");

        // 1. Parti diverse da tre -> 400 Bad Request
        if (parti.length != 3) {
            throw new RequestException(400, "Bad Request", "Sintassi errata: usare LEGGI /<risorsa> ARCH/1.0.");
        }

        String comando = parti[0];
        String risorsa = parti[1];
        String versione = parti[2];

        // 2. Risorsa che non inizia con / -> 400 Bad Request
        if (!risorsa.startsWith("/")) {
            throw new RequestException(400, "Bad Request", "La risorsa deve iniziare con '/'.");
        }

        // 3. Versione che non inizia con ARCH/ -> 400 Bad Request
        if (!versione.startsWith("ARCH/")) {
            throw new RequestException(400, "Bad Request", "Formato versione non valido (atteso ARCH/...).");
        }

        // 4. Versione ARCH/ diversa da ARCH/1.0 -> 505 Version Not Supported
        if (!versione.equals("ARCH/1.0")) {
            throw new RequestException(505, "Version Not Supported", "Versione \"" + versione + "\" non supportata.");
        }

        // 5. Comando diverso da LEGGI -> 501 Not Implemented
        if (!comando.equals("LEGGI")) {
            throw new RequestException(501, "Not Implemented", "Comando \"" + comando + "\" non supportato.");
        }

        // Estrazione del nome file rimuovendo la '/' iniziale e applicazione controllo nome
        String nomeFile = risorsa.substring(1);
        if (!nomeValido(nomeFile)) {
            throw new RequestException(400, "Bad Request", "Nome risorsa \"" + risorsa + "\" non valido.");
        }

        return new Request(comando, nomeFile, versione);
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

    public String getVersione() {
        return versione;
    }
}
