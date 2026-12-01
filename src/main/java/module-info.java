
module toynetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    exports app to javafx.graphics;
    opens controller to javafx.fxml;
    opens Domain to javafx.base;
}
