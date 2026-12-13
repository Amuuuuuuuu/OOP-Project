import dao.jdbc.JdbcPieceJointeDAO;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class JdbcPieceJointeDAOOwnershipTest {
    public static void main(String[] args) throws Exception {
        verifyOwnerScopedUpdate(1, false, true);
        verifyOwnerScopedUpdate(0, true, true);  // Description déjà identique.
        verifyOwnerScopedUpdate(0, false, false); // Autre auteur ou ligne absente.
        System.out.println("JdbcPieceJointeDAOOwnershipTest: OK");
    }

    private static void verifyOwnerScopedUpdate(int affectedRows, boolean ownerExists,
                                                boolean expected) throws Exception {
        List<String> sqlStatements = new ArrayList<>();
        List<Map<Integer, Object>> parameterSets = new ArrayList<>();

        Connection connection = (Connection) Proxy.newProxyInstance(
                JdbcPieceJointeDAOOwnershipTest.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("prepareStatement")) {
                        sqlStatements.add((String) args[0]);
                        Map<Integer, Object> parameters = new HashMap<>();
                        parameterSets.add(parameters);
                        return Proxy.newProxyInstance(
                                JdbcPieceJointeDAOOwnershipTest.class.getClassLoader(),
                                new Class<?>[]{PreparedStatement.class},
                                (statementProxy, statementMethod, statementArgs) -> {
                                    switch (statementMethod.getName()) {
                                        case "setString", "setLong" -> {
                                            parameters.put((Integer) statementArgs[0], statementArgs[1]);
                                            return null;
                                        }
                                        case "executeUpdate" -> { return affectedRows; }
                                        case "executeQuery" -> {
                                            return Proxy.newProxyInstance(
                                                    JdbcPieceJointeDAOOwnershipTest.class.getClassLoader(),
                                                    new Class<?>[]{ResultSet.class},
                                                    (rsProxy, rsMethod, rsArgs) -> {
                                                        if (rsMethod.getName().equals("next")) return ownerExists;
                                                        if (rsMethod.getName().equals("close")) return null;
                                                        return defaultValue(rsMethod.getReturnType());
                                                    });
                                        }
                                        case "close" -> { return null; }
                                        default -> { return defaultValue(statementMethod.getReturnType()); }
                                    }
                                });
                    }
                    return defaultValue(method.getReturnType());
                });

        boolean updated = new JdbcPieceJointeDAO(connection)
                .updateDescriptionIfAuthor(17L, 42L, "Description corrigée");

        assert updated == expected;
        assert sqlStatements.get(0).contains(
                "UPDATE piece_jointe SET description = ? WHERE id_piece_jointe = ? AND id_auteur = ?");
        Map<Integer, Object> updateParameters = parameterSets.get(0);
        assert "Description corrigée".equals(updateParameters.get(1));
        assert Long.valueOf(17L).equals(updateParameters.get(2));
        assert Long.valueOf(42L).equals(updateParameters.get(3));

        if (affectedRows == 0) {
            assert sqlStatements.size() == 2;
            assert sqlStatements.get(1).contains(
                    "SELECT 1 FROM piece_jointe WHERE id_piece_jointe = ? AND id_auteur = ?");
            Map<Integer, Object> ownershipParameters = parameterSets.get(1);
            assert Long.valueOf(17L).equals(ownershipParameters.get(1));
            assert Long.valueOf(42L).equals(ownershipParameters.get(2));
        } else {
            assert sqlStatements.size() == 1;
        }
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
