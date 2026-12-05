module socialnetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    opens gui to javafx.fxml;
    opens domain to javafx.base, javafx.fxml;
    opens service;

    exports gui;
    exports domain;
    exports domain.validators;
    exports repository;
    exports service;
    exports util.paging;
    exports utils.observer;
}