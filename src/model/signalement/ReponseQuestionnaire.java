package model.signalement;

import java.time.LocalDateTime;

/** Représente une réponse fournie par un citoyen au questionnaire d'un signalement. */
public class ReponseQuestionnaire {
    private long idReponse;
    private String codeQuestion;
    private String valeurReponse;
    private LocalDateTime dateReponse;
    private Signalement signalement;

    public ReponseQuestionnaire() {
        this.dateReponse = LocalDateTime.now();
    }

    public long getIdReponse() { return idReponse; }
    public void setIdReponse(long idReponse) { this.idReponse = idReponse; }
    public String getCodeQuestion() { return codeQuestion; }
    public void setCodeQuestion(String codeQuestion) { this.codeQuestion = codeQuestion; }
    public String getValeurReponse() { return valeurReponse; }
    public void setValeurReponse(String valeurReponse) { this.valeurReponse = valeurReponse; }
    public LocalDateTime getDateReponse() { return dateReponse; }
    public void setDateReponse(LocalDateTime dateReponse) { this.dateReponse = dateReponse; }
    public Signalement getSignalement() { return signalement; }
    public void setSignalement(Signalement signalement) { this.signalement = signalement; }
}
