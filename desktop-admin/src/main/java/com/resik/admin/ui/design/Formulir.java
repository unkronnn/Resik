package com.resik.admin.ui.design;

import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.File;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Formulir di dalam {@link Lembar}. Pengiriman berjalan di latar; bila server menolak, isian tetap ada
 * dan pesannya tampil di formulir.
 */
public final class Formulir {

    /** Pekerjaan yang dijalankan di latar dengan nilai isian. */
    public interface Kirim<T> { T jalankan(Map<String, String> nilai) throws Exception; }

    private final String judul;
    private final String keterangan;
    private final String teksTombol;
    private final VBox isi = new VBox(14);
    private final Map<String, Supplier<String>> nilai = new LinkedHashMap<>();
    private final Map<String, String> wajib = new LinkedHashMap<>();
    private Node pertama;
    private boolean harusDiisi;

    public Formulir(String judul, String keterangan, String teksTombol) {
        this.judul = judul;
        this.keterangan = keterangan;
        this.teksTombol = teksTombol;
    }

    public Formulir teks(String kunci, String label, Object awal) {
        TextField f = Ui.textField();
        f.setText(teksDari(awal));
        return tambah(kunci, label, f, f::getText);
    }

    public Formulir area(String kunci, String label, Object awal, int baris) {
        TextArea f = new TextArea(teksDari(awal));
        f.setWrapText(true);
        f.setPrefRowCount(baris);
        f.getStyleClass().add("input-area");
        return tambah(kunci, label, f, f::getText);
    }

    public Formulir sandi(String kunci, String label) {
        PasswordField f = Ui.passwordField("");
        return tambah(kunci, label, f, f::getText);
    }

    public Formulir tanggal(String kunci, String label, LocalDate awal) {
        DatePicker f = Ui.datePicker();
        f.setValue(awal);
        f.setMaxWidth(Double.MAX_VALUE);
        f.setEditable(false);
        return tambah(kunci, label, f, () -> f.getValue() == null ? "" : f.getValue().toString());
    }

    /** Pilihan dengan nilai (kunci peta) yang berbeda dari teks yang dibaca pengguna. */
    public Formulir pilihan(String kunci, String label, Map<String, String> opsi, String awal) {
        ComboBox<String> f = Ui.comboBox();
        f.setItems(FXCollections.observableArrayList(opsi.keySet()));
        f.setConverter(new StringConverter<>() {
            @Override public String toString(String k) { return k == null ? "" : opsi.getOrDefault(k, k); }
            @Override public String fromString(String s) { return s; }
        });
        f.setValue(awal);
        f.setMaxWidth(Double.MAX_VALUE);
        return tambah(kunci, label, f, () -> f.getValue() == null ? "" : f.getValue());
    }

    public Formulir gambar(String kunci, String label) {
        String[] path = {""};
        Button b = Ui.button("Pilih gambar", "btn-secondary");
        b.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Gambar JPG atau PNG", "*.jpg", "*.jpeg", "*.png"));
            File file = fc.showOpenDialog(b.getScene().getWindow());
            if (file != null) { path[0] = file.getAbsolutePath(); b.setText(file.getName()); }
        });
        return tambah(kunci, label, b, () -> path[0]);
    }

    public Formulir node(Node n) {
        isi.getChildren().add(n);
        return this;
    }

    /** Nilai dari kendali buatan sendiri yang dipasang lewat {@link #node}. */
    public Formulir nilai(String kunci, Supplier<String> ambil) {
        nilai.put(kunci, ambil);
        return this;
    }

    /** Menandai isian terakhir sebagai wajib. */
    public Formulir wajib() {
        String kunci = null;
        for (String k : nilai.keySet()) kunci = k;
        VBox kotak = (VBox) isi.getChildren().get(isi.getChildren().size() - 1);
        wajib.put(kunci, ((Label) kotak.getChildren().get(0)).getText());
        return this;
    }

    /** Lembar tidak bisa ditutup sampai berhasil dikirim. */
    public Formulir harusDiisi() {
        harusDiisi = true;
        return this;
    }

    private Formulir tambah(String kunci, String label, Node f, Supplier<String> ambil) {
        Label l = new Label(label);
        l.getStyleClass().add("label-isian");
        l.setLabelFor(f);
        isi.getChildren().add(new VBox(6, l, f));
        nilai.put(kunci, ambil);
        if (pertama == null) pertama = f;
        return this;
    }

    public <T> void buka(Kirim<T> kirim, Consumer<T> sukses) {
        Label pesan = new Label();
        pesan.getStyleClass().add("auth-error-banner");
        pesan.setWrapText(true);
        pesan.setMaxWidth(Double.MAX_VALUE);
        pesan.managedProperty().bind(pesan.visibleProperty());
        pesan.setVisible(false);
        isi.getChildren().add(pesan);
        Lembar lembar = new Lembar(judul, keterangan, isi, 480);
        lembar.setBisaDitutup(!harusDiisi);
        Button simpan = Ui.button(teksTombol, "btn-primary");
        simpan.setDefaultButton(true);
        Consumer<String> tolak = m -> {
            pesan.setText(m);
            pesan.setVisible(true);
            Gerak.geleng(lembar.panel());
        };
        simpan.setOnAction(e -> {
            Map<String, String> v = new LinkedHashMap<>();
            nilai.forEach((k, s) -> v.put(k, s.get() == null ? "" : s.get().trim()));
            for (var w : wajib.entrySet()) {
                if (v.get(w.getKey()).isEmpty()) { tolak.accept(w.getValue() + " wajib diisi."); return; }
            }
            pesan.setVisible(false);
            simpan.setDisable(true);
            simpan.setText("Mengirim...");
            Runnable pulih = () -> { simpan.setDisable(false); simpan.setText(teksTombol); };
            Latar.jalankan(() -> kirim.jalankan(v), hasil -> {
                lembar.setBisaDitutup(true);
                lembar.tutup();
                sukses.accept(hasil);
            }, m -> { pulih.run(); tolak.accept(m); });
        });
        if (!harusDiisi) lembar.tombol(Ui.button("Batal", "btn-ghost", e -> lembar.tutup()));
        lembar.tombol(simpan).buka();
        if (pertama != null) pertama.requestFocus();
    }

    private static String teksDari(Object o) { return o == null ? "" : String.valueOf(o); }

    /** Peta pilihan berurutan dari pasangan nilai dan teks. */
    public static Map<String, String> opsi(String... pasangan) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < pasangan.length; i += 2) m.put(pasangan[i], pasangan[i + 1]);
        return m;
    }

    public static <T> Map<String, String> opsi(Iterable<T> data, Function<T, String> kunci, Function<T, String> teks) {
        Map<String, String> m = new LinkedHashMap<>();
        for (T t : data) m.put(kunci.apply(t), teks.apply(t));
        return m;
    }
}
