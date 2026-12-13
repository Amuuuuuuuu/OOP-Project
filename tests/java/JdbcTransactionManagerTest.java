import dao.jdbc.JdbcTransactionManager;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class JdbcTransactionManagerTest {
    public static void main(String[] args) throws Exception {
        List<String> events = new ArrayList<>();
        AtomicBoolean closed = new AtomicBoolean(false);

        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, arguments) -> {
                    switch (method.getName()) {
                        case "setAutoCommit":
                            return null;
                        case "commit":
                            events.add("commit");
                            throw new SQLException("Simulated uncertain commit");
                        case "rollback":
                            events.add("rollback");
                            return null;
                        case "close":
                            closed.set(true);
                            events.add("close");
                            return null;
                        case "isClosed":
                            return closed.get();
                        case "toString":
                            return "TestConnection";
                        default:
                            if (method.getReturnType().equals(boolean.class)) return false;
                            if (method.getReturnType().equals(int.class)) return 0;
                            if (method.getReturnType().equals(long.class)) return 0L;
                            return null;
                    }
                });

        JdbcTransactionManager manager = new JdbcTransactionManager(() -> connection);
        boolean commitFailed = false;
        try {
            manager.executeInTransaction(
                    ignored -> "result",
                    (activeConnection, failure) -> {
                        if (closed.get()) throw new AssertionError("Connection closed before failure handler.");
                        events.add("mark-uncertain");
                    },
                    (activeConnection, commitConfirmed, rollbackConfirmed) -> {
                        events.add("completion:" + commitConfirmed + ":" + rollbackConfirmed);
                    });
        } catch (SQLException expected) {
            commitFailed = true;
        }

        assert commitFailed;
        assert events.equals(List.of("commit", "mark-uncertain", "rollback", "completion:false:true", "close")) : events;
        assert closed.get();

        List<String> rollbackEvents = new ArrayList<>();
        Connection secondConnection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("setAutoCommit")) return null;
                    if (method.getName().equals("rollback")) { rollbackEvents.add("rollback"); return null; }
                    if (method.getName().equals("close")) { rollbackEvents.add("close"); return null; }
                    if (method.getName().equals("commit")) { rollbackEvents.add("commit"); return null; }
                    if (method.getReturnType().equals(boolean.class)) return false;
                    return null;
                });
        JdbcTransactionManager secondManager = new JdbcTransactionManager(() -> secondConnection);
        AtomicBoolean callbackSkipped = new AtomicBoolean(false);
        try {
            secondManager.executeInTransaction(
                    ignored -> { throw new SQLException("Operation failed before commit"); },
                    (activeConnection, failure) -> callbackSkipped.set(true),
                    (activeConnection, commitConfirmed, rollbackConfirmed) ->
                            rollbackEvents.add("completion:" + commitConfirmed + ":" + rollbackConfirmed));
        } catch (SQLException expected) {
            // Expected rollback.
        }
        assert !callbackSkipped.get();
        assert rollbackEvents.equals(List.of("rollback", "completion:false:true", "close")) : rollbackEvents;

        List<String> successEvents = new ArrayList<>();
        Connection successConnection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("setAutoCommit")) return null;
                    if (method.getName().equals("commit")) { successEvents.add("commit"); return null; }
                    if (method.getName().equals("rollback")) { successEvents.add("rollback"); return null; }
                    if (method.getName().equals("close")) { successEvents.add("close"); return null; }
                    if (method.getReturnType().equals(boolean.class)) return false;
                    return null;
                });
        JdbcTransactionManager successManager = new JdbcTransactionManager(() -> successConnection);
        String success = successManager.executeInTransaction(
                ignored -> "committed",
                (activeConnection, failure) -> { throw new AssertionError("Failure handler must not run."); },
                (activeConnection, commitConfirmed, rollbackConfirmed) ->
                        successEvents.add("completion:" + commitConfirmed + ":" + rollbackConfirmed));
        assert success.equals("committed");
        assert successEvents.equals(List.of("commit", "completion:true:false", "close")) : successEvents;

        List<String> callbackFailureEvents = new ArrayList<>();
        Connection callbackFailureConnection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("setAutoCommit")) return null;
                    if (method.getName().equals("commit")) { callbackFailureEvents.add("commit"); return null; }
                    if (method.getName().equals("rollback")) { callbackFailureEvents.add("rollback"); return null; }
                    if (method.getName().equals("close")) { callbackFailureEvents.add("close"); return null; }
                    if (method.getReturnType().equals(boolean.class)) return false;
                    return null;
                });
        JdbcTransactionManager callbackFailureManager =
                new JdbcTransactionManager(() -> callbackFailureConnection);
        boolean completionFailureReported = false;
        try {
            callbackFailureManager.executeInTransaction(
                    ignored -> 42L,
                    (activeConnection, failure) -> { },
                    (activeConnection, commitConfirmed, rollbackConfirmed) -> {
                        callbackFailureEvents.add("completion:" + commitConfirmed);
                        throw new IllegalStateException("Simulated cleanup callback failure");
                    });
        } catch (dao.jdbc.SqlTransactionCompletionException expected) {
            completionFailureReported = true;
            assert expected.isCommitConfirmed();
            assert Long.valueOf(42L).equals(expected.getTransactionResult());
        }
        assert completionFailureReported;
        assert callbackFailureEvents.equals(List.of("commit", "completion:true", "close"))
                : callbackFailureEvents;

        System.out.println("JdbcTransactionManagerTest: OK");
    }
}
