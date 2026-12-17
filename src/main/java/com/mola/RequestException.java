package com.mola;

public class RequestException extends Exception {

    private final int codice;
    private final String frase;
    private final String messaggioUtente;

    public RequestException(int codice, String frase, String messaggioUtente) {
        super(codice + " " + frase + ": " + messaggioUtente);
        this.codice = codice;
        this.frase = frase;
        this.messaggioUtente = messaggioUtente;
    }

    public int getCodice() {
        return codice;
    }

    public String getFrase() {
        return frase;
    }

    public String getMessaggioUtente() {
        return messaggioUtente;
    }
}
