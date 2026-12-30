package com.resik.admin.ui.design;

import com.resik.admin.service.ApiException;
import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Menjalankan pekerjaan jaringan di luar thread JavaFX, lalu mengembalikan hasilnya ke layar. */
public final class Latar {

    private static final ExecutorService KOLAM = Executors.newFixedThreadPool(6, r -> {
        Thread t = new Thread(r, "resik-latar");
        t.setDaemon(true);
        return t;
    });

    private Latar() { }

    public static <T> void jalankan(Callable<T> kerja, Consumer<T> sukses, Consumer<String> gagal) {
        KOLAM.submit(() -> {
            try {
                T hasil = kerja.call();
                Platform.runLater(() -> sukses.accept(hasil));
            } catch (ApiException | IllegalArgumentException | SecurityException e) {
                Platform.runLater(() -> gagal.accept(e.getMessage()));
            } catch (Exception e) {
                System.getLogger("resik").log(System.Logger.Level.ERROR, "Pekerjaan latar gagal", e);
                Platform.runLater(() -> gagal.accept("Terjadi kesalahan di aplikasi. Coba lagi."));
            }
        });
    }
}
