module com.progressdiary {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;

    requires mysql.connector.j;
    requires kernel;
    requires layout;
    requires io;

    opens com.progressdiary to javafx.fxml;
    opens com.progressdiary.controller to javafx.fxml;
    opens com.progressdiary.model to javafx.base;
    opens com.progressdiary.dao to javafx.base;
    opens com.progressdiary.util to javafx.base; // Добавьте эту строку

    exports com.progressdiary;
    exports com.progressdiary.controller;
    exports com.progressdiary.model;
    exports com.progressdiary.dao;
    exports com.progressdiary.util; // Добавьте эту строку
}