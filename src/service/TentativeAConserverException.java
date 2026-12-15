package service;

/** Signale qu'une tentative doit rester intacte jusqu'à la réconciliation. */
public final class TentativeAConserverException extends java.io.IOException {
    public TentativeAConserverException(String message) { super(message); }
    public TentativeAConserverException(String message, Throwable cause) { super(message, cause); }
}
