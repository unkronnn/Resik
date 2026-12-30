package com.resik.api.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Pembatas percobaan berbasis jendela waktu di memori (satu instance server). */
@Component
public class PembatasPercobaan {

    private static final int BATAS_KUNCI = 10_000;
    private final Map<String, Deque<Long>> catatan = new ConcurrentHashMap<>();

    /** Menolak dengan 429 bila jumlah catatan pada jendela waktu sudah mencapai batas. */
    public void periksa(String kunci, int maksimal, Duration jendela) {
        int[] jumlah = {0};
        catatan.computeIfPresent(kunci, (k, waktu) -> {
            buangKedaluwarsa(waktu, jendela);
            jumlah[0] = waktu.size();
            return waktu.isEmpty() ? null : waktu;
        });
        if (jumlah[0] >= maksimal) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Terlalu banyak percobaan. Coba lagi dalam beberapa menit.");
        }
    }

    public void catat(String kunci) {
        if (catatan.size() > BATAS_KUNCI) {
            catatan.values().removeIf(w -> {
                synchronized (w) { return w.isEmpty() || System.currentTimeMillis() - w.peekLast() > 3_600_000L; }
            });
        }
        catatan.compute(kunci, (k, waktu) -> {
            Deque<Long> w = waktu != null ? waktu : new ArrayDeque<>();
            synchronized (w) { w.addLast(System.currentTimeMillis()); }
            return w;
        });
    }

    public void bersihkan(String kunci) {
        catatan.remove(kunci);
    }

    private void buangKedaluwarsa(Deque<Long> waktu, Duration jendela) {
        long batas = System.currentTimeMillis() - jendela.toMillis();
        synchronized (waktu) {
            while (!waktu.isEmpty() && waktu.peekFirst() < batas) waktu.pollFirst();
        }
    }
}
