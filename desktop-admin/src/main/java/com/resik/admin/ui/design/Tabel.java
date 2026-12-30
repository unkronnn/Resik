package com.resik.admin.ui.design;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Tabel ringkas dengan pencarian, lencana status, dan tombol aksi per baris. */
public final class Tabel<T> {

    private final TableView<T> view = Ui.table();
    private FilteredList<T> data = new FilteredList<>(FXCollections.observableArrayList());
    private Predicate<T> saring = t -> true;
    private String cari = "";
    private Function<T, String> teksCari = t -> "";

    public Tabel(String kosongJudul, String kosongTeks) {
        view.setPlaceholder(new EmptyState(kosongJudul, kosongTeks));
        view.setItems(data);
        // Tinggi mengikuti isi: tabel pendek tidak menyisakan ruang kosong besar.
        view.setFixedCellSize(46);
        view.setMinHeight(240);
        aturTinggi();
    }

    public Tabel<T> kolom(String judul, double bobot, Function<T, String> f) {
        kolomTeks(judul, bobot, f);
        return this;
    }

    public Tabel<T> angka(String judul, double bobot, Function<T, String> f) {
        TableColumn<T, String> c = kolomTeks(judul, bobot, f);
        c.setCellFactory(k -> new TableCell<>() {
            @Override protected void updateItem(String s, boolean kosong) {
                super.updateItem(s, kosong);
                setText(kosong ? null : s);
                getStyleClass().remove("angka");
                getStyleClass().add("angka");
            }
        });
        c.setStyle("-fx-alignment: CENTER-RIGHT;");
        c.getStyleClass().add("kolom-angka");
        return this;
    }

    public Tabel<T> status(String judul, double bobot, Function<T, String> f) {
        Ui.statusColumn(kolomTeks(judul, bobot, f));
        return this;
    }

    public Tabel<T> aksi(double lebar, Function<T, List<Button>> f) {
        TableColumn<T, T> c = new TableColumn<>("");
        c.setCellValueFactory(d -> new javafx.beans.property.ReadOnlyObjectWrapper<>(d.getValue()));
        c.setSortable(false);
        c.setMinWidth(lebar);
        c.setMaxWidth(lebar);
        c.setCellFactory(k -> new TableCell<>() {
            @Override protected void updateItem(T t, boolean kosong) {
                super.updateItem(t, kosong);
                if (kosong || t == null) { setGraphic(null); return; }
                HBox h = new HBox(6);
                h.setAlignment(Pos.CENTER_RIGHT);
                for (Button b : f.apply(t)) {
                    b.setStyle("-fx-padding: 5 11; -fx-font-size: 11.5px;");
                    b.setMinWidth(Button.USE_PREF_SIZE);
                    h.getChildren().add(b);
                }
                setGraphic(h);
            }
        });
        view.getColumns().add(c);
        return this;
    }

    public Tabel<T> klik(Consumer<T> aksi) {
        view.setRowFactory(tv -> {
            TableRow<T> r = new TableRow<>();
            r.setOnMouseClicked(e -> { if (!r.isEmpty() && e.getClickCount() == 1) aksi.accept(r.getItem()); });
            r.setStyle("-fx-cursor: hand;");
            return r;
        });
        view.setOnKeyPressed(e -> {
            T t = view.getSelectionModel().getSelectedItem();
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER && t != null) aksi.accept(t);
        });
        return this;
    }

    public TextField pencarian(String petunjuk, Function<T, String> f) {
        teksCari = f;
        TextField t = Ui.searchField(petunjuk);
        t.textProperty().addListener((o, a, b) -> { cari = b.trim().toLowerCase(Locale.ROOT); terapkan(); });
        return t;
    }

    public void saring(Predicate<T> p) {
        saring = p;
        terapkan();
    }

    public void isi(Collection<T> items) {
        data = new FilteredList<>(FXCollections.observableArrayList(items));
        terapkan();
        view.setItems(data);
        aturTinggi();
    }

    public int jumlahTampil() { return data.size(); }

    public TableView<T> view() { return view; }

    public Node kartu(String judul, String keterangan, Node kanan, Node bawah) {
        return Ui.tableCard(judul, keterangan, kanan, bawah, view);
    }

    private void terapkan() {
        data.setPredicate(t -> saring.test(t)
                && (cari.isEmpty() || String.valueOf(teksCari.apply(t)).toLowerCase(Locale.ROOT).contains(cari)));
        aturTinggi();
    }

    private void aturTinggi() {
        view.setPrefHeight(Math.max(240, Math.min(560, 48 + data.size() * 46.0)));
    }

    private TableColumn<T, String> kolomTeks(String judul, double bobot, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(judul);
        c.setCellValueFactory(d -> new SimpleStringProperty(f.apply(d.getValue())));
        c.setPrefWidth(bobot * 100);
        c.setMinWidth(Math.max(50, Math.min(90, bobot * 60)));
        view.getColumns().add(c);
        return c;
    }
}
