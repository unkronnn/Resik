package com.resik.admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * WebSocket client for receiving real-time chat notifications from the backend.
 * Uses Java 11+ built-in java.net.http.WebSocket — no extra dependencies needed.
 */
public class ChatWebSocketClient {

    private static final ObjectMapper mapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private volatile WebSocket webSocket;
    private final String wsUrl;
    private final Consumer<Map<String, Object>> messageHandler;
    private final Runnable onConnect;
    private final Runnable onDisconnect;
    private volatile boolean running = false;
    private final AtomicBoolean reconnectScheduled = new AtomicBoolean(false);
    private volatile ScheduledFuture<?> pingTask;
    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "ws-reconnect");
                t.setDaemon(true);
                return t;
            });

    public ChatWebSocketClient(String apiUrl, Consumer<Map<String, Object>> messageHandler,
                               Runnable onConnect, Runnable onDisconnect) {
        String base = apiUrl == null ? "" : apiUrl.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/api")) {
            base = base.substring(0, base.length() - 4);
        }
        this.wsUrl = base.replace("http://", "ws://").replace("https://", "wss://")
                + "/ws/chat";
        this.messageHandler = messageHandler;
        this.onConnect = onConnect;
        this.onDisconnect = onDisconnect;
    }

    public void connect() {
        running = true;
        doConnect();
    }

    private void doConnect() {
        if (!running || scheduler.isShutdown()) return;
        reconnectScheduled.set(false);
        try {
            CompletableFuture<WebSocket> wsFuture = httpClient.newWebSocketBuilder()
                    .header("Authorization", "Bearer " + com.resik.admin.config.AppConfig.authToken)
                    .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {

                        private final StringBuilder textBuffer = new StringBuilder();

                        @Override
                        public void onOpen(WebSocket ws) {
                            WebSocket.Listener.super.onOpen(ws);
                            ChatWebSocketClient.this.webSocket = ws;
                            cancelPing();
                            if (!scheduler.isShutdown()) {
                                pingTask = scheduler.scheduleAtFixedRate(() -> {
                                    try {
                                        if (running && webSocket != null) {
                                            webSocket.sendText("{\"type\":\"ping\"}", true);
                                        }
                                    } catch (Exception ignored) { }
                                }, 30, 30, TimeUnit.SECONDS);
                            }
                            if (onConnect != null) onConnect.run();
                        }

                        @Override
                        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                            textBuffer.append(data);
                            if (last) {
                                String payload = textBuffer.toString();
                                textBuffer.setLength(0);
                                try {
                                    @SuppressWarnings("unchecked")
                                    Map<String, Object> msg = mapper.readValue(payload, Map.class);
                                    if (messageHandler != null) {
                                        messageHandler.accept(msg);
                                    }
                                } catch (Exception ignored) {
                                    // Ignore non-JSON or pong payloads
                                }
                            }
                            return WebSocket.Listener.super.onText(ws, data, last);
                        }

                        @Override
                        public void onError(WebSocket ws, Throwable error) {
                            WebSocket.Listener.super.onError(ws, error);
                            handleDisconnect();
                        }

                        @Override
                        public CompletionStage<?> onClose(WebSocket ws, int statusCode, String reason) {
                            handleDisconnect();
                            return null;
                        }
                    });

            wsFuture.thenAccept(ws -> this.webSocket = ws).exceptionally(ex -> {
                handleDisconnect();
                return null;
            });
        } catch (Exception e) {
            handleDisconnect();
        }
    }

    private void cancelPing() {
        ScheduledFuture<?> current = pingTask;
        if (current != null) {
            current.cancel(false);
            pingTask = null;
        }
    }

    private void handleDisconnect() {
        cancelPing();
        if (onDisconnect != null) onDisconnect.run();
        if (running && !scheduler.isShutdown() && reconnectScheduled.compareAndSet(false, true)) {
            scheduler.schedule(this::doConnect, 3, TimeUnit.SECONDS);
        }
    }

    public void disconnect() {
        running = false;
        cancelPing();
        scheduler.shutdownNow();
        WebSocket ws = this.webSocket;
        this.webSocket = null;
        if (ws != null) {
            try {
                ws.sendClose(WebSocket.NORMAL_CLOSURE, "Client disconnect");
            } catch (Exception ignored) { }
        }
    }
}
