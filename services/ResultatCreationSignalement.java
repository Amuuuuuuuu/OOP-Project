package service;

/** Résultat public d'une création, sans exposer le hash ni générer le secret anonyme. */
public record ResultatCreationSignalement(
        long idSignalement,
        String reference,
        boolean dejaCree,
        boolean creeAnonymement) {
    public ResultatCreationSignalement {
        if (idSignalement <= 0 || reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("Résultat de création invalide.");
        }
    }
}
