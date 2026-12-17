package com.mola;

public class RequestException extends Exception {

    private final String codiceErrore;

    public RequestException(String codiceErrore) {
        super(codiceErrore);
        this.codiceErrore = codiceErrore;
    }

    public String getCodiceErrore() {
        return codiceErrore;
    }
}
