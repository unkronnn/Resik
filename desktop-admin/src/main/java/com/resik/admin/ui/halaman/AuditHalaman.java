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
public final class AuditHalaman extends Halaman {

    public AuditHalaman(Konteks k) { super(k, "Catatan aktivitas", "Siapa mengubah apa, dan kapan. Catatan ini tidak bisa diubah."); }

    @Override public void muat() {
        ambil(() -> ApiService.daftar("/audit"), d -> {
            Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada catatan", "Aktivitas muncul di sini.")
                    .kolom("Waktu", 1, n -> F.waktu(F.s(n, "createdAt"))).kolom("Pelaku", 1.5, n -> F.s(n, "adminNama")).kolom("Tindakan", 1.3, n -> F.rapi(F.s(n, "aksi"))).kolom("Rincian", 3, n -> F.s(n, "detail"));
            t.isi(d);
            isi(t.kartu("Aktivitas terbaru", null, t.pencarian("Cari pelaku atau rincian", n -> F.s(n, "adminNama") + F.s(n, "aksi") + F.s(n, "detail")), null));
        });
    }
}
