import dao.jdbc.JdbcPieceJointeDAO;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.HashMap;
import java.util.Map;

public final class JdbcPieceJointeDAOOwnershipTest {
    public static void main(String[] args) throws Exception {
        verifyOwnerScopedUpdate(1, false, true);
        verifyOwnerScopedUpdate(0, true, true); // Description déjà identique.
        verifyOwnerScopedUpdate(0, false, false); // Autre auteur ou ligne absente.
        System.out.println("JdbcPieceJointeDAOOwnershipTest: OK");
    }

    private static void verifyOwnerScopedUpdate(int affectedRows, boolean ownerExists,
                                                boolean expected) throws Exception {
        Map<Integer, Object> parameters = new HashMap<>();
        String[] sql = new String[1];

        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                JdbcPieceJointeDAOOwnershipTest.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setString", "setLong" -> {
                            parameters.put((Integer) args[0], args[1]);
                            return null;
                        }
                        case "executeUpdate" -> { return affectedRows; }
                        case "executeQuery" -> {
                            return Proxy.newProxyInstance(
                                    JdbcPieceJointeDAOOwnershipTest.class.getClassLoader(),
                                    new Class<?>[]{java.sql.ResultSet.class},
                                    (rsProxy, rsMethod, rsArgs) -> {
                                        if (rsMethod.getName().equals("next")) return ownerExists;
                                        if (rsMethod.getName().equals("close")) return null;
                                        if (rsMethod.getName().equals("toString")) return "TestResultSet";
                                        return defaultValue(rsMethod.getReturnType());
                                    });
                        }
                        case "close" -> { return null; }
                        case "isClosed" -> { return false; }
                        case "toString" -> { return "TestPreparedStatement"; }
                        default -> { return defaultValue(method.getReturnType()); }
                    }
                });

        Connection connection = (Connection) Proxy.newProxyInstance(
                JdbcPieceJointeDAOOwnershipTest.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("prepareStatement")) {
                        sql[0] = (String) args[0];
                        return statement;
                    }
                    if (method.getName().equals("toString")) return "TestConnection";
                    return defaultValue(method.getReturnType());
                });

        boolean updated = new JdbcPieceJointeDAO(connection)
                .updateDescriptionIfAuthor(17L, 42L, "Description corrigée");

        assert updated == expected;
        assert sql[0].contains("id_piece_jointe = ? AND id_auteur = ?")
                : "L'UPDATE doit inclure l'identifiant de l'auteur.";
        assert Long.valueOf(17L).equals(parameters.get(4)) || affectedRows == 1;
        assert Long.valueOf(42L).equals(parameters.get(5)) || affectedRows == 1;
        assert "Description corrigée".equals(parameters.get(1));
        assert Long.valueOf(17L).equals(parameters.get(2));
        assert Long.valueOf(42L).equals(parameters.get(3));
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == char.class) return (char) 0;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        return null;
    }
}
