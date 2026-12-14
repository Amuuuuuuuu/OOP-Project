package service;

/** La zone doit être choisie manuellement avant de pouvoir poursuivre la création. */
public final class SelectionZoneRequiseException extends IllegalArgumentException {
    public SelectionZoneRequiseException(String message) { super(message); }
}
