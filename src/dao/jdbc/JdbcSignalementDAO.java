package dao.jdbc;

import dao.interfaces.SignalementDAO;
import model.enums.*;
import model.signalement.Signalement;
import model.geographie.ZoneGeographique;
import model.utilisateur.Citoyen;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import java.util.UUID;

/** Implémentation JDBC de la table signalement. */
public class JdbcSignalementDAO extends JdbcDaoSupport implements SignalementDAO {
    public JdbcSignalementDAO(){super();}
    public JdbcSignalementDAO(Connection connection){super(connection);}

    private static final String SELECT = """
        SELECT id_signalement,id_operation,reference,id_citoyen_lie,id_zone,
               id_signalement_original,titre,description,date_creation,
               date_modification,date_decision,type_probleme,priorite_suggeree,
               priorite,statut,latitude,longitude,adresse,cree_anonymement
          FROM signalement
        """;

    private Signalement map(ResultSet r)throws SQLException {
        Signalement s=new Signalement();
        s.setId(r.getLong("id_signalement"));
        s.setIdOperation(UUID.fromString(r.getString("id_operation")));
        s.setReference(r.getString("reference"));
        s.setTitre(r.getString("titre"));
        s.setDescription(r.getString("description"));
        s.setDateCreation(r.getObject("date_creation", java.time.LocalDateTime.class));
        s.setDateModification(r.getObject("date_modification", java.time.LocalDateTime.class));
        java.time.LocalDateTime decision=r.getObject("date_decision", java.time.LocalDateTime.class);
        s.setDateDecision(decision);
        s.setTypeProbleme(TypeProbleme.valueOf(r.getString("type_probleme")));
        s.setPrioriteSuggeree(Priorite.valueOf(r.getString("priorite_suggeree")));
        String priority=r.getString("priorite");
        s.setPriorite(priority==null?null:Priorite.valueOf(priority));
        s.setStatut(StatutSignalement.valueOf(r.getString("statut")));
        s.setLatitude(r.getBigDecimal("latitude"));
        s.setLongitude(r.getBigDecimal("longitude"));
        s.setAdresse(r.getString("adresse"));
        s.setCreeAnonymement(r.getBoolean("cree_anonymement"));
        long citizenId=r.getLong("id_citoyen_lie");
        if(!r.wasNull()){Citoyen c=new Citoyen();c.setId(citizenId);s.setCitoyenLie(c);}
        ZoneGeographique z=new ZoneGeographique();z.setId(r.getLong("id_zone"));s.setZone(z);
        long originalId=r.getLong("id_signalement_original");
        if(!r.wasNull()){Signalement original=new Signalement();original.setId(originalId);s.setSignalementOriginal(original);}
        return s;
    }

    public Optional<Signalement> findById(long id)throws SQLException {
        return one("WHERE id_signalement=?",id);
    }

    @Override
    public Optional<Signalement> findByIdForUpdate(long id) throws SQLException {
        return withConnection(c -> {
            try (PreparedStatement p = c.prepareStatement(SELECT + " WHERE id_signalement=? FOR UPDATE")) {
                p.setLong(1, id);
                try (ResultSet r = p.executeQuery()) {
                    return r.next() ? Optional.of(map(r)) : Optional.empty();
                }
            }
        });
    }
    public Optional<Signalement> findByReference(String reference)throws SQLException {
        return withConnection(c->{try(PreparedStatement p=c.prepareStatement(SELECT+" WHERE reference=?")){p.setString(1,reference);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}}});
    }

    @Override
    public Optional<String> findTrackingCodeHashByReference(String reference) throws SQLException {
        if (reference == null || reference.trim().isEmpty()) {
            throw new IllegalArgumentException("La référence du signalement est obligatoire.");
        }
        return withConnection(connection -> {
            String sql = "SELECT code_suivi_hash FROM signalement "
                    + "WHERE reference = ? AND cree_anonymement = TRUE";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, reference);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    String hash = rs.getString("code_suivi_hash");
                    return Optional.ofNullable(hash);
                }
            }
        });
    }
    public Optional<Signalement> findByOperationId(UUID operationId)throws SQLException {
        if(operationId==null)throw new IllegalArgumentException("Identifiant d'opération obligatoire.");
        return withConnection(c->{try(PreparedStatement p=c.prepareStatement(SELECT+" WHERE id_operation=?")){p.setString(1,operationId.toString());try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}}});
    }
    public List<Signalement> findByStatut(StatutSignalement statut)throws SQLException {
        if(statut==null)throw new IllegalArgumentException("Statut obligatoire.");
        return withConnection(c->{List<Signalement>a=new ArrayList<>();try(PreparedStatement p=c.prepareStatement(SELECT+" WHERE statut=? ORDER BY date_creation DESC,id_signalement DESC")){p.setString(1,statut.name());try(ResultSet r=p.executeQuery()){while(r.next())a.add(map(r));}}return a;});
    }
    private Optional<Signalement> one(String where,long id)throws SQLException {
        return withConnection(c->{try(PreparedStatement p=c.prepareStatement(SELECT+" "+where)){p.setLong(1,id);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}}});
    }

    public long insert(Signalement s,String codeSuiviHash)throws SQLException {
        if(s==null||s.getIdOperation()==null||s.getReference()==null||s.getTitre()==null||s.getDescription()==null||s.getTypeProbleme()==null||s.getPrioriteSuggeree()==null||s.getStatut()==null||s.getZone()==null)
            throw new IllegalArgumentException("Les données obligatoires du signalement sont incomplètes.");
        if(s.isCreeAnonymement()&&(codeSuiviHash==null||!codeSuiviHash.matches("[0-9a-fA-F]{64}")))
            throw new IllegalArgumentException("Un signalement anonyme exige une empreinte SHA-256 hexadécimale.");
        if(!s.isCreeAnonymement()&&codeSuiviHash!=null)
            throw new IllegalArgumentException("Un signalement non anonyme ne doit pas stocker de code de suivi.");
        return withConnection(c->{
            String q="INSERT INTO signalement(id_operation,reference,id_citoyen_lie,id_zone,code_suivi_hash,titre,description,date_creation,date_decision,type_probleme,priorite_suggeree,priorite,statut,latitude,longitude,adresse,cree_anonymement) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
            try(PreparedStatement p=c.prepareStatement(q,Statement.RETURN_GENERATED_KEYS)){
                p.setString(1,s.getIdOperation().toString());p.setString(2,s.getReference());
                if(s.getCitoyenLie()==null)p.setNull(3,Types.BIGINT);else p.setLong(3,s.getCitoyenLie().getId());
                p.setLong(4,s.getZone().getId());p.setString(5,codeSuiviHash);p.setString(6,s.getTitre());p.setString(7,s.getDescription());
                p.setObject(8,s.getDateCreation());
                if(s.getDateDecision()==null)p.setNull(9,Types.TIMESTAMP);else p.setObject(9,s.getDateDecision());
                p.setString(10,s.getTypeProbleme().name());p.setString(11,s.getPrioriteSuggeree().name());
                if(s.getPriorite()==null)p.setNull(12,Types.VARCHAR);else p.setString(12,s.getPriorite().name());
                p.setString(13,s.getStatut().name());p.setBigDecimal(14,s.getLatitude());p.setBigDecimal(15,s.getLongitude());p.setString(16,s.getAdresse());p.setBoolean(17,s.isCreeAnonymement());
                if(p.executeUpdate()!=1)throw new SQLException("Insertion du signalement échouée.");
                try(ResultSet k=p.getGeneratedKeys()){if(!k.next())throw new SQLException("ID signalement absent.");s.setId(k.getLong(1));return s.getId();}
            }
        });
    }

    public void updateStatus(long id,StatutSignalement statut,java.time.LocalDateTime dateDecision)throws SQLException {
        if(statut==null||statut==StatutSignalement.DOUBLON)throw new IllegalArgumentException("Statut ordinaire invalide.");
        withConnection(c->{String q="UPDATE signalement SET statut=?,date_decision=? WHERE id_signalement=?";try(PreparedStatement p=c.prepareStatement(q)){p.setString(1,statut.name());if(dateDecision==null)p.setNull(2,Types.TIMESTAMP);else p.setObject(2,dateDecision);p.setLong(3,id);if(p.executeUpdate()!=1)throw new SQLException("Signalement introuvable.");}return null;});
    }

    public void updateDetails(Signalement s)throws SQLException {
        if(s==null||s.getZone()==null)throw new IllegalArgumentException("Signalement et zone obligatoires.");
        withConnection(c->{
            boolean storedAnonymous;
            try(PreparedStatement check=c.prepareStatement(
                    "SELECT cree_anonymement FROM signalement WHERE id_signalement=?")){
                check.setLong(1,s.getId());
                try(ResultSet r=check.executeQuery()){
                    if(!r.next())throw new SQLException("Signalement introuvable.");
                    storedAnonymous=r.getBoolean("cree_anonymement");
                }
            }
            if(storedAnonymous!=s.isCreeAnonymement())
                throw new IllegalArgumentException("Le mode de création anonyme est immuable via updateDetails; le hash de suivi doit être traité par une opération dédiée.");

            String q="UPDATE signalement SET id_citoyen_lie=?,id_zone=?,titre=?,description=?,type_probleme=?,priorite_suggeree=?,priorite=?,latitude=?,longitude=?,adresse=? WHERE id_signalement=?";
            try(PreparedStatement p=c.prepareStatement(q)){
                if(s.getCitoyenLie()==null)p.setNull(1,Types.BIGINT);else p.setLong(1,s.getCitoyenLie().getId());
                p.setLong(2,s.getZone().getId());p.setString(3,s.getTitre());p.setString(4,s.getDescription());p.setString(5,s.getTypeProbleme().name());p.setString(6,s.getPrioriteSuggeree().name());
                if(s.getPriorite()==null)p.setNull(7,Types.VARCHAR);else p.setString(7,s.getPriorite().name());
                p.setBigDecimal(8,s.getLatitude());p.setBigDecimal(9,s.getLongitude());p.setString(10,s.getAdresse());p.setLong(11,s.getId());p.executeUpdate();
            }
            return null;
        });
    }

    public void markAsDuplicate(long id,long originalId)throws SQLException {
        if(id==originalId)throw new IllegalArgumentException("Un signalement ne peut pas être son propre original.");
        withConnection(c->{String q="UPDATE signalement SET statut='DOUBLON',id_signalement_original=? WHERE id_signalement=?";try(PreparedStatement p=c.prepareStatement(q)){p.setLong(1,originalId);p.setLong(2,id);if(p.executeUpdate()!=1)throw new SQLException("Signalement introuvable.");}return null;});
    }
}
