package dao.jdbc;

import java.sql.SQLException;

/**
 * Signale un échec du callback de completion sans masquer le résultat SQL.
 * Lorsque commitConfirmed vaut true, la transaction est définitivement validée
 * et transactionResult contient le résultat de l'opération métier.
 */
public final class SqlTransactionCompletionException extends SQLException {
    private final boolean commitConfirmed;
    private final Object transactionResult;

    public SqlTransactionCompletionException(
            boolean commitConfirmed, Object transactionResult, Throwable cause) {
        super(commitConfirmed
                ? "COMMIT confirmé, mais le callback de completion a échoué."
                : "ROLLBACK confirmé, mais le callback de completion a échoué.", cause);
        this.commitConfirmed = commitConfirmed;
        this.transactionResult = transactionResult;
    }

    public boolean isCommitConfirmed() {
        return commitConfirmed;
    }

    public Object getTransactionResult() {
        return transactionResult;
    }
}
