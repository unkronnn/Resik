package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.config.AppConfig;
import com.resik.admin.dao.TransaksiDAO;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.*;
import com.resik.admin.ui.design.*;
import com.resik.admin.util.FormValidator;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public final class PeringkatHalaman extends Halaman {

    private String periode = "BULANAN";

    public PeringkatHalaman(Konteks k) { super(k, "Peringkat warga", "Poin dari setoran yang sudah ditimbang."); }

    @Override public void muat() {
        ambil(() -> ApiService.daftar("/leaderboard?periode=" + periode), d -> {
            Node pilih = segmen(Formulir.opsi("HARIAN", "Hari ini", "MINGGUAN", "7 hari", "BULANAN", "30 hari", "TAHUNAN", "Setahun", "SEMUA", "Sejak awal"), periode, p -> { periode = p; muat(); });
            List<JsonNode> ada = d.stream().filter(n -> n.path("poin").asInt() > 0).toList();
            if (ada.isEmpty()) { isi(pilih, new EmptyState("Belum ada setoran", "Belum ada warga yang menyetor pada periode ini.")); return; }
            double maks = ada.get(0).path("poin").asDouble();
            VBox daftar = Ui.card();
            daftar.setSpacing(12);
            for (JsonNode n : ada) {
                int r = n.path("rank").asInt();
                Label no = new Label(String.valueOf(r));
                no.getStyleClass().add("angka");
                no.setStyle("-fx-font-size: " + (r <= 3 ? 26 : 17) + "px; -fx-text-fill: " + (r <= 3 ? "-resik-success-text" : "-resik-text-muted") + ";");
                no.setMinWidth(38);
                Label poin = new Label();
                poin.getStyleClass().add("angka");
                poin.setStyle("-fx-font-size: 17px;");
                poin.setMinWidth(90);
                poin.setAlignment(Pos.CENTER_RIGHT);
                Gerak.hitung(poin, n.path("poin").asDouble(), v -> F.bulat(v) + " poin");
                StackPane batang = AnalyticsCharts.miniProgressBar(n.path("poin").asDouble() / maks, null, 12);
                VBox tengah = new VBox(6, Ui.heading(F.s(n, "nama")), batang);
                HBox.setHgrow(tengah, Priority.ALWAYS);
                HBox h = new HBox(14, no, Ui.avatar(F.s(n, "nama"), r <= 3 ? 44 : 34), tengah, poin);
                h.setAlignment(Pos.CENTER_LEFT);
                daftar.getChildren().add(h);
            }
            Gerak.masuk(daftar.getChildren());
            isi(pilih, daftar);
        });
    }
}
