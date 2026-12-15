package model.questionnaire;

/** Option proposée pour une question, avec son score et son éventuel effet prioritaire. */
public record OptionReponse(String code, String libelle, int score, boolean prioriteCritique) {
    public OptionReponse {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Code d'option obligatoire.");
        if (libelle == null || libelle.isBlank()) throw new IllegalArgumentException("Libellé d'option obligatoire.");
        if (score < 0) throw new IllegalArgumentException("Un score ne peut pas être négatif.");
        code = code.trim();
        libelle = libelle.trim();
    }
}