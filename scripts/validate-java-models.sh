#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD_DIR="$ROOT_DIR/build/java-models"
MODEL_SOURCE_DIR="$ROOT_DIR/src/model"
DAO_INTERFACE_DIR="$ROOT_DIR/src/dao/interfaces"
DAO_JDBC_DIR="$ROOT_DIR/src/dao/jdbc"
CONFIG_SOURCE_DIR="$ROOT_DIR/src/config"
SERVICE_SOURCE_DIR="$ROOT_DIR/src/service"
BACKEND_SOURCE_DIR="$ROOT_DIR/src/backend"
CLIENT_HTTP_SOURCE_DIR="$ROOT_DIR/src/client/http"
MODEL_TEST_FILE="$ROOT_DIR/tests/java/ModelValidationTest.java"
SERVICE_TEST_FILE="$ROOT_DIR/tests/java/NotificationServicePolymorphismTest.java"
SIGNALEMENT_SERVICE_TEST_FILE="$ROOT_DIR/tests/java/SignalementServiceAuthorizationTest.java"
QUESTIONNAIRE_SERVICE_TEST_FILE="$ROOT_DIR/tests/java/QuestionnaireServiceTest.java"
STOCKAGE_PRIVE_TEST_FILE="$ROOT_DIR/tests/java/StockagePriveContractTest.java"
DISK_STOCKAGE_PRIVE_TEST_FILE="$ROOT_DIR/tests/java/DiskStockagePriveTest.java"
JDBC_TRANSACTION_MANAGER_TEST_FILE="$ROOT_DIR/tests/java/JdbcTransactionManagerTest.java"
PIECE_JOINTE_SERVICE_TEST_FILE="$ROOT_DIR/tests/java/PieceJointeServiceAuthorizationTest.java"
JDBC_PIECE_JOINTE_OWNERSHIP_TEST_FILE="$ROOT_DIR/tests/java/JdbcPieceJointeDAOOwnershipTest.java"
ATTACHMENT_ACCESS_TEST_FILE="$ROOT_DIR/tests/java/AutorisationPieceJointeTest.java"
VALIDATE_ATTACHMENT_FILE_TEST="$ROOT_DIR/tests/java/ValidateurFichierPieceJointeTest.java"
STOCKAGE_CONFIG_TEST="$ROOT_DIR/tests/java/ConfigurationStockagePriveTest.java"
RECONCILIATION_SERVICE_TEST_FILE="$ROOT_DIR/tests/java/ReconciliationServiceTest.java"
CREATION_SIGNALEMENT_SERVICE_TEST_FILE="$ROOT_DIR/tests/java/CreationSignalementServiceTest.java"
AUTHENTIFICATION_SERVICE_TEST_FILE="$ROOT_DIR/tests/java/AuthentificationServiceTest.java"
GESTIONNAIRE_SESSIONS_TEST_FILE="$ROOT_DIR/tests/java/GestionnaireSessionsTest.java"
GESTIONNAIRE_REQUETES_TEST_FILE="$ROOT_DIR/tests/java/GestionnaireRequetesAuthentifieesTest.java"
BACKEND_AUTHENTIFICATION_TEST_FILE="$ROOT_DIR/tests/java/BackendAuthentificationTest.java"
HTTP_BACKEND_TEST_FILE="$ROOT_DIR/tests/java/ServeurHttpBackendTest.java"
CLIENT_AUTH_TEST_FILE="$ROOT_DIR/tests/java/client/http/AuthApiTest.java"

command -v javac >/dev/null 2>&1 || { echo "ERROR: javac is required."; exit 1; }
command -v java >/dev/null 2>&1 || { echo "ERROR: java is required."; exit 1; }

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"

mvn --batch-mode --no-transfer-progress -q dependency:build-classpath \
  -Dmdep.outputFile="$BUILD_DIR/dependencies.classpath" -Dmdep.includeScope=test
DEPENDENCY_CLASSPATH="$(cat "$BUILD_DIR/dependencies.classpath")"
if [[ -d "$ROOT_DIR/src/main/resources" ]]; then
  cp -R "$ROOT_DIR/src/main/resources/." "$BUILD_DIR/"
fi

mapfile -t SOURCES < <(find "$MODEL_SOURCE_DIR" "$DAO_INTERFACE_DIR" "$DAO_JDBC_DIR" "$CONFIG_SOURCE_DIR" "$SERVICE_SOURCE_DIR" "$BACKEND_SOURCE_DIR" "$CLIENT_HTTP_SOURCE_DIR" -type f -name '*.java' | sort)
if [[ ${#SOURCES[@]} -eq 0 ]]; then
  echo "ERROR: no Java model sources found."
  exit 1
fi

javac -encoding UTF-8 -cp "$DEPENDENCY_CLASSPATH" -d "$BUILD_DIR" "${SOURCES[@]}" "$MODEL_TEST_FILE" "$SERVICE_TEST_FILE" "$SIGNALEMENT_SERVICE_TEST_FILE" "$QUESTIONNAIRE_SERVICE_TEST_FILE" "$STOCKAGE_PRIVE_TEST_FILE" "$DISK_STOCKAGE_PRIVE_TEST_FILE" "$JDBC_TRANSACTION_MANAGER_TEST_FILE" "$PIECE_JOINTE_SERVICE_TEST_FILE" "$JDBC_PIECE_JOINTE_OWNERSHIP_TEST_FILE" "$ATTACHMENT_ACCESS_TEST_FILE" "$VALIDATE_ATTACHMENT_FILE_TEST" "$STOCKAGE_CONFIG_TEST" "$RECONCILIATION_SERVICE_TEST_FILE" "$CREATION_SIGNALEMENT_SERVICE_TEST_FILE" "$AUTHENTIFICATION_SERVICE_TEST_FILE" "$GESTIONNAIRE_SESSIONS_TEST_FILE" "$GESTIONNAIRE_REQUETES_TEST_FILE" "$BACKEND_AUTHENTIFICATION_TEST_FILE" "$HTTP_BACKEND_TEST_FILE" "$CLIENT_AUTH_TEST_FILE"
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" ModelValidationTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" NotificationServicePolymorphismTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" SignalementServiceAuthorizationTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" QuestionnaireServiceTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" StockagePriveContractTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" DiskStockagePriveTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" JdbcTransactionManagerTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" PieceJointeServiceAuthorizationTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" JdbcPieceJointeDAOOwnershipTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" AutorisationPieceJointeTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" ValidateurFichierPieceJointeTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" service.stockage.ConfigurationStockagePriveTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" ReconciliationServiceTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" CreationSignalementServiceTest

java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" AuthentificationServiceTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" service.authentification.GestionnaireSessionsTest

java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" service.authentification.GestionnaireRequetesAuthentifieesTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" service.authentification.BackendAuthentificationTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" backend.http.ServeurHttpBackendTest
java -ea -cp "$BUILD_DIR:$DEPENDENCY_CLASSPATH" client.http.AuthApiTest
