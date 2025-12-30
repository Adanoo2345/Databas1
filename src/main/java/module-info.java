module se.kth.adanoo.databas1 {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.kordamp.bootstrapfx.core;
    requires java.sql;

    opens se.kth.adanoo.databas1 to javafx.fxml;
    opens se.kth.adanoo.databas1.view to javafx.fxml;
    opens se.kth.adanoo.databas1.controller to javafx.fxml;

    // ✅ behövs för TableView PropertyValueFactory (reflection på Book)
    opens se.kth.adanoo.databas1.model to javafx.base;

    exports se.kth.adanoo.databas1;
    exports se.kth.adanoo.databas1.view;
}
