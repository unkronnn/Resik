package com.resik.admin.ui.design;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.function.DoubleFunction;

/** Kartu angka utama dengan hitungan berjalan. */
public final class StatCard extends VBox {

    public StatCard(String judul, double nilai, DoubleFunction<String> format, String keterangan) {
        super(5);
        getStyleClass().addAll("glass-card", "stat-card");
        setPadding(new Insets(16, 18, 16, 18));
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        Label j = new Label(judul);
        j.getStyleClass().add("kpi-caption");
        Label v = new Label();
        v.getStyleClass().add("kpi-value");
        v.setMinWidth(0);
        Label k = new Label(keterangan);
        k.getStyleClass().add("kpi-hint");
        k.setWrapText(true);
        getChildren().addAll(j, v, k);
        Gerak.hitung(v, nilai, format);
    }

    public StatCard klik(Runnable aksi) {
        getStyleClass().add("kartu-klik");
        setOnMouseClicked(e -> aksi.run());
        Gerak.angkat(this);
        return this;
    }
}
