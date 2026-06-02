# LAN Based Multiplayer Pictionary Game with JavaFX Sockets RMI and JDBC

## Requirements

Before running the project in IntelliJ:

1. Install JDK 21 or later.
2. Download the JavaFX SDK.
3. Add the JavaFX SDK to the project's module path.
4. Download and add the SQLite JDBC driver (`sqlite-jdbc-x.x.x.jar`) to the project libraries.
5. Configure VM Options:

--module-path "PATH_TO_JAVAFX/lib" --add-modules javafx.controls,javafx.fxml

6. Build and run `application.Main`.

The application will automatically create the SQLite database and required tables on first launch.
