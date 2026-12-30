package com.resik.api.lokal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resik.api.service.Midtrans;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/** Pengganti Midtrans untuk mencoba alur bayar di komputer sendiri tanpa akun dan tanpa uang. Hanya ada di kode tes. */
final class MidtransTiruan {

    private record Pesanan(long jumlah, boolean lunas) { }

    private static final Map<String, Pesanan> PESANAN = new ConcurrentHashMap<>();
    private static final ObjectMapper JSON = new ObjectMapper();

    private MidtransTiruan() { }

    static String jalankan(int port, String server, String kunci) throws IOException {
        String alamat = "http://127.0.0.1:" + port;
        HttpServer h = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        h.setExecutor(Executors.newCachedThreadPool(r -> { Thread t = new Thread(r); t.setDaemon(true); return t; }));
        h.createContext("/snap/v1/transactions", x -> {
            JsonNode d = JSON.readTree(x.getRequestBody()).path("transaction_details");
            PESANAN.put(d.path("order_id").asText(), new Pesanan(d.path("gross_amount").asLong(), false));
            jawab(x, 201, "application/json", "{\"redirect_url\":\"" + alamat + "/bayar/" + d.path("order_id").asText() + "\"}");
        });
        h.createContext("/v2/", x -> {
            String order = x.getRequestURI().getPath().split("/")[2];
            Pesanan p = PESANAN.get(order);
            jawab(x, 200, "application/json", p == null || !p.lunas() ? "{\"status_code\":\"404\"}" : isi(order, p, kunci));
        });
        h.createContext("/bayar/", x -> {
            String order = x.getRequestURI().getPath().substring("/bayar/".length());
            Pesanan p = PESANAN.get(order);
            if (p == null) { jawab(x, 404, "text/plain", "Tidak ada"); return; }
            if (x.getRequestMethod().equals("POST")) {
                PESANAN.put(order, new Pesanan(p.jumlah(), true));
                try {
                    HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(server + "/api/pembayaran/midtrans")).header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(isi(order, p, kunci))).build(), HttpResponse.BodyHandlers.discarding());
                } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                x.getResponseHeaders().add("Location", server + "/pembayaran/selesai");
                x.sendResponseHeaders(303, -1);
                x.close();
                return;
            }
            jawab(x, 200, "text/html;charset=UTF-8", "<meta name=viewport content='width=device-width'><body style='font:18px sans-serif;padding:32px'><h2>Pembayaran tiruan</h2><p>Hanya untuk uji di komputer ini.</p><p>Rp "
                    + p.jumlah() + "</p><form method=post><button style='font-size:18px;padding:12px 20px'>Anggap sudah dibayar</button></form>");
        });
        h.start();
        return alamat;
    }

    private static String isi(String order, Pesanan p, String kunci) {
        String jumlah = p.jumlah() + ".00";
        return "{\"order_id\":\"" + order + "\",\"status_code\":\"200\",\"transaction_status\":\"settlement\",\"currency\":\"IDR\",\"payment_type\":\"qris\",\"gross_amount\":\"" + jumlah
                + "\",\"signature_key\":\"" + Midtrans.sha512(order + "200" + jumlah + kunci) + "\"}";
    }

    private static void jawab(HttpExchange x, int kode, String tipe, String isi) throws IOException {
        byte[] b = isi.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().add("Content-Type", tipe);
        x.sendResponseHeaders(kode, b.length);
        try (var o = x.getResponseBody()) { o.write(b); }
    }
}
