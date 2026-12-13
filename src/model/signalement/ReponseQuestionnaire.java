package model.signalement;

import java.time.LocalDateTime;

/** Réponse historisée avec la version exacte du questionnaire utilisée. */
public class ReponseQuestionnaire {
    private long idReponse;
    private String codeQuestion;
    private String valeurReponse;
    private String versionDefinition;
    private LocalDateTime dateReponse;
    private Signalement signalement;

    public ReponseQuestionnaire() {
        this.dateReponse = LocalDateTime.now();
    }

    public long getIdReponse() { return idReponse; }
    public void setIdReponse(long idReponse) {
        if (idReponse < 0) throw new IllegalArgumentException("Identifiant de réponse invalide.");
        this.idReponse = idReponse;
    }
    public String getCodeQuestion() { return codeQuestion; }
    public void setCodeQuestion(String codeQuestion) {
        if (codeQuestion == null || codeQuestion.isBlank()) throw new IllegalArgumentException("Code de question obligatoire.");
        this.codeQuestion = codeQuestion.trim();
    }
    public String getValeurReponse() { return valeurReponse; }
    public void setValeurReponse(String valeurReponse) {
        if (valeurReponse == null || valeurReponse.isBlank()) throw new IllegalArgumentException("Valeur de réponse obligatoire.");
        this.valeurReponse = valeurReponse.trim();
    }
    public String getVersionDefinition() { return versionDefinition; }
    public void setVersionDefinition(String versionDefinition) {
        if (versionDefinition == null || versionDefinition.isBlank())
            throw new IllegalArgumentException("Version de définition obligatoire.");
        this.versionDefinition = versionDefinition.trim();
    }
    public LocalDateTime getDateReponse() { return dateReponse; }
    public void setDateReponse(LocalDateTime dateReponse) {
        if (dateReponse == null) throw new IllegalArgumentException("Date de réponse obligatoire.");
        this.dateReponse = dateReponse;
    }
    public Signalement getSignalement() { return signalement; }
    public void setSignalement(Signalement signalement) {
        if (signalement == null) throw new IllegalArgumentException("Signalement obligatoire.");
        this.signalement = signalement;
    }
}