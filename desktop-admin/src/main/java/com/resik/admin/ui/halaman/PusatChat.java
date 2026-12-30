package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.ChatWebSocketClient;
import com.resik.admin.ui.design.Latar;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

/** Menjaga daftar percakapan tetap terbaru selama aplikasi terbuka, di halaman mana pun. */
public final class PusatChat {

    public final ObservableList<JsonNode> percakapan = FXCollections.observableArrayList();
    public final IntegerProperty belumDibaca = new SimpleIntegerProperty();
    public final BooleanProperty terhubung = new SimpleBooleanProperty();
    /** Bertambah setiap ada pesan baru dari server. */
    public final LongProperty denyut = new SimpleLongProperty();
    private final ChatWebSocketClient ws = new ChatWebSocketClient(AppConfig.API_BASE_URL,
            m -> { if (!"pong".equals(m.get("type"))) Platform.runLater(this::adaPesan); },
            () -> Platform.runLater(() -> { terhubung.set(true); adaPesan(); }),
            () -> Platform.runLater(() -> terhubung.set(false)));

    public void mulai() {
        ws.connect();
        segarkan();
    }

    public void berhenti() { ws.disconnect(); }

    private void adaPesan() {
        denyut.set(denyut.get() + 1);
        segarkan();
    }

    public void segarkan() {
        Latar.jalankan(() -> ApiService.daftar("/chat/latest"), (List<JsonNode> d) -> {
            percakapan.setAll(d);
            belumDibaca.set((int) d.stream().filter(PusatChat::baru).count());
        }, m -> { });
    }

    static boolean baru(JsonNode c) {
        return "USER".equals(c.path("pengirim").asText()) && !c.path("isRead").asBoolean();
    }
}
