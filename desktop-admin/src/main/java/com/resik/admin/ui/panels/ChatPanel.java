package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiClient;
import com.resik.admin.service.ChatWebSocketClient;
import com.resik.admin.ui.CrudDialog;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.awt.Toolkit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;

/**
 * Modular real-time chat panel & floating chat popup powered by WebSocket + REST sync.
 */
public final class ChatPanel {

    private final DashboardContext ctx;
    private final IntConsumer onUnreadChange;
    private final Runnable onIncomingPulse;

    private Stage chatPopupStage;
    private Timeline chatTimeline;
    private ChatWebSocketClient chatWsClient;
    private String currentChatUserId;
    private ListView<String> popupClientList;
    private ListView<HBox> popupChatList;
    private TextField popupMsgField;
    private volatile boolean isUpdatingClientList = false;
    private int unreadCount = 0;

    private final AtomicBoolean chatPollingInProgress = new AtomicBoolean(false);
    private final Map<String, String> clientNames = new ConcurrentHashMap<>();
    private final Map<String, String> clientPreviews = new ConcurrentHashMap<>();
    private final Map<String, String> clientTimes = new ConcurrentHashMap<>();
    private final Map<String, Boolean> clientHasUnread = new ConcurrentHashMap<>();

    public ChatPanel(DashboardContext ctx, IntConsumer onUnreadChange, Runnable onIncomingPulse) {
        this.ctx = ctx;
        this.onUnreadChange = onUnreadChange != null ? onUnreadChange : c -> {};
        this.onIncomingPulse = onIncomingPulse != null ? onIncomingPulse : () -> {};
    }

    public int unreadCount() {
        return unreadCount;
    }

    public void startGlobalSync() {
        if (AppConfig.DEMO_MODE) return;
        connectChatWebSocket(new Label(), new Label());
    }

    public void disconnect() {
        if (chatTimeline != null) {
            chatTimeline.stop();
            chatTimeline = null;
        }
        if (chatWsClient != null) {
            chatWsClient.disconnect();
            chatWsClient = null;
        }
        if (chatPopupStage != null && chatPopupStage.isShowing()) {
            chatPopupStage.close();
        }
    }

    public void showPopup() {
        if (chatPopupStage != null && chatPopupStage.isShowing()) {
            chatPopupStage.toFront();
            return;
        }
        Stage stage = new Stage();
        chatPopupStage = stage;
        stage.initStyle(StageStyle.UTILITY);
        stage.setTitle("Pesan");
        stage.setOnHidden(ev -> {
            popupClientList = null;
            popupChatList = null;
            popupMsgField = null;
            chatPopupStage = null;
        });

        HBox chatRoot = new HBox();
        chatRoot.setMinSize(780, 500);
        chatRoot.setPrefSize(780, 500);
        chatRoot.setStyle("-fx-background-color: -resik-surface-1; -fx-background-radius: 20; -fx-border-color: -resik-border-default; -fx-border-width: 1; -fx-border-radius: 20;");
        Theme.bindRoot(chatRoot);

        VBox leftPanel = new VBox();
        leftPanel.setPrefWidth(310);
        leftPanel.setMinWidth(310);
        leftPanel.setStyle("-fx-background-color: -resik-surface-1; -fx-background-radius: 20 0 0 20; -fx-border-color: -resik-border-subtle; -fx-border-width: 0 1 0 0;");

        HBox leftHeader = new HBox(10);
        leftHeader.setPadding(new Insets(14, 16, 12, 16));
        leftHeader.setStyle("-fx-background-color: -resik-surface-2; -fx-background-radius: 20 0 0 0; -fx-border-color: -resik-border-subtle; -fx-border-width: 0 0 1 0;");
        leftHeader.setAlignment(Pos.CENTER_LEFT);
        Label statusDot = new Label("●");
        statusDot.setStyle("-fx-text-fill: #FBBF24; -fx-font-size: 12px;");
        Label headerTitle = new Label("Pesan");
        headerTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: -resik-text;");
        Region hs = new Region();
        HBox.setHgrow(hs, Priority.ALWAYS);
        leftHeader.getChildren().addAll(statusDot, headerTitle, hs);

        popupClientList = new ListView<>();
        popupClientList.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        VBox.setVgrow(popupClientList, Priority.ALWAYS);
        installClientCellFactory(popupClientList, 22, 13, 12);
        leftPanel.getChildren().addAll(leftHeader, popupClientList);

        VBox rightPanel = new VBox();
        rightPanel.setStyle("-fx-background-color: -resik-canvas; -fx-background-radius: 0 20 20 0;");
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        HBox chatHeader = new HBox(10);
        chatHeader.setPadding(new Insets(12, 18, 12, 18));
        chatHeader.setStyle("-fx-background-color: -resik-surface-2; -fx-background-radius: 0 20 0 0; -fx-border-color: -resik-border-subtle; -fx-border-width: 0 0 1 0;");
        chatHeader.setAlignment(Pos.CENTER_LEFT);

        Circle chatAvatar = new Circle(18, Color.web(Theme.ACCENT_LIGHT));
        Label chatAvatarInit = new Label("?");
        chatAvatarInit.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: white;");
        StackPane chatAvatarPane = new StackPane(chatAvatar, chatAvatarInit);

        VBox chatTitleBox = new VBox(2);
        Label chatName = new Label("Pilih percakapan");
        chatName.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: -resik-text;");
        Label chatStatus = new Label("");
        chatStatus.setStyle("-fx-font-size: 11px; -fx-text-fill: -resik-text-secondary;");
        chatTitleBox.getChildren().addAll(chatName, chatStatus);

        Region hs2 = new Region();
        HBox.setHgrow(hs2, Priority.ALWAYS);
        chatHeader.getChildren().addAll(chatAvatarPane, chatTitleBox, hs2);

        popupChatList = new ListView<>();
        popupChatList.setStyle("-fx-background-color: -resik-canvas; -fx-border-color: transparent;");
        VBox.setVgrow(popupChatList, Priority.ALWAYS);
        installBubbleCellFactory(popupChatList);

        HBox inputRow = new HBox(8);
        inputRow.setPadding(new Insets(10, 16, 10, 16));
        inputRow.setStyle("-fx-background-color: -resik-surface-1; -fx-border-color: -resik-border-subtle; -fx-border-width: 1 0 0 0;");
        inputRow.setAlignment(Pos.CENTER);

        popupMsgField = Ui.textField("Ketik pesan...");
        popupMsgField.setDisable(true);
        HBox.setHgrow(popupMsgField, Priority.ALWAYS);
        popupMsgField.setOnAction(e -> doAdminSend(popupMsgField));
        Button sendBtn = Ui.button("Kirim", "btn-primary", e -> doAdminSend(popupMsgField));
        inputRow.getChildren().addAll(popupMsgField, sendBtn);

        rightPanel.getChildren().addAll(chatHeader, popupChatList, inputRow);
        chatRoot.getChildren().addAll(leftPanel, rightPanel);

        Scene scene = new Scene(chatRoot);
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        stage.setScene(scene);
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        stage.setX(Math.max(bounds.getMinX() + 16, bounds.getMaxX() - 780 - 24));
        stage.setY(Math.max(bounds.getMinY() + 16, bounds.getMaxY() - 572));
        stage.show();

        popupClientList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (isUpdatingClientList || newVal == null) return;
            String[] parts = newVal.split("\\|", -1);
            String uid = parts[0];
            String nama = clientNames.getOrDefault(uid, "User #" + uid);
            currentChatUserId = uid;
            popupMsgField.setDisable(false);
            popupMsgField.setPromptText("Ketik balasan...");
            chatName.setText(nama);
            chatStatus.setText("Online");
            chatAvatarInit.setText(nama.substring(0, 1).toUpperCase());
            clientHasUnread.put(uid, false);
            new Thread(() -> {
                loadChatMessagesAsync(uid);
                markMessagesRead(uid);
            }).start();
        });

        new Thread(() -> {
            loadClientListAsync(popupClientList);
            Platform.runLater(() -> {
                if (popupClientList != null && !popupClientList.getItems().isEmpty()) {
                    popupClientList.getSelectionModel().select(0);
                }
            });
        }).start();

        connectChatWebSocket(statusDot, chatStatus);
    }

    public void show() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Chat Client");

        HBox chatRoot = new HBox();
        chatRoot.setStyle("-fx-background-radius: 18;");
        chatRoot.setMinWidth(0);
        chatRoot.setMinHeight(460);
        HBox.setHgrow(chatRoot, Priority.ALWAYS);
        VBox.setVgrow(chatRoot, Priority.ALWAYS);

        Runnable syncChatHeight = () -> {
            if (ctx.contentScroll().getViewportBounds() != null) {
                double avail = ctx.contentScroll().getViewportBounds().getHeight() - 48;
                chatRoot.setPrefHeight(Math.max(460, avail));
            }
        };
        syncChatHeight.run();
        ctx.contentScroll().viewportBoundsProperty().addListener((obs, oldB, newB) -> syncChatHeight.run());

        VBox leftPanel = new VBox();
        leftPanel.setPrefWidth(280);
        leftPanel.setMinWidth(220);
        leftPanel.setMaxWidth(320);
        leftPanel.setStyle("-fx-background-color: -resik-surface-1; -fx-background-radius: 20 0 0 20; -fx-border-color: -resik-border-default; -fx-border-width: 1;");

        HBox leftHeader = new HBox(10);
        leftHeader.setPadding(new Insets(16, 16, 12, 16));
        leftHeader.setStyle("-fx-background-color: -resik-surface-2; -fx-background-radius: 20 0 0 0; -fx-border-color: -resik-border-subtle; -fx-border-width: 0 0 1 0;");
        leftHeader.setAlignment(Pos.CENTER_LEFT);

        Label statusDot = new Label("●");
        statusDot.setStyle("-fx-font-size: 14px; -fx-text-fill: #FBBF24;");
        Label headerTitle = new Label("Percakapan");
        headerTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: -resik-text;");
        Region hdrSpacer = new Region();
        HBox.setHgrow(hdrSpacer, Priority.ALWAYS);
        Button refreshChatBtn = Ui.button("⟳", "btn-secondary", e -> new Thread(() -> loadClientListAsync(findClientList())).start());
        leftHeader.getChildren().addAll(statusDot, headerTitle, hdrSpacer, refreshChatBtn);

        ListView<String> clientList = new ListView<>();
        clientList.setId("clientList");
        clientList.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        VBox.setVgrow(clientList, Priority.ALWAYS);
        installClientCellFactory(clientList, 22, 14, 12.5);
        leftPanel.getChildren().addAll(leftHeader, clientList);

        VBox rightPanel = new VBox();
        HBox.setHgrow(rightPanel, Priority.ALWAYS);
        rightPanel.setStyle("-fx-background-color: -resik-canvas; -fx-background-radius: 0 20 20 0; -fx-border-color: -resik-border-default; -fx-border-width: 1 1 1 0;");

        HBox chatHeaderBar = new HBox(12);
        chatHeaderBar.setId("chatHeaderBar");
        chatHeaderBar.setPadding(new Insets(12, 20, 12, 20));
        chatHeaderBar.setStyle("-fx-background-color: -resik-surface-2; -fx-background-radius: 0 20 0 0; -fx-border-color: -resik-border-subtle; -fx-border-width: 0 0 1 0;");
        chatHeaderBar.setAlignment(Pos.CENTER_LEFT);

        Circle chatAvatar = new Circle(20, Color.web(Theme.ACCENT_LIGHT));
        Label chatAvatarInit = new Label("?");
        chatAvatarInit.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: white;");
        StackPane chatAvatarPane = new StackPane(chatAvatar, chatAvatarInit);

        VBox chatTitleBox = new VBox(2);
        Label chatName = new Label("Pilih percakapan");
        chatName.setId("chatName");
        chatName.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: -resik-text;");
        Label chatStatus = new Label("");
        chatStatus.setId("chatStatus");
        chatStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: -resik-text-secondary;");
        chatTitleBox.getChildren().addAll(chatName, chatStatus);

        Region hdrSpacer2 = new Region();
        HBox.setHgrow(hdrSpacer2, Priority.ALWAYS);
        chatHeaderBar.getChildren().addAll(chatAvatarPane, chatTitleBox, hdrSpacer2);

        ListView<HBox> chatList = new ListView<>();
        chatList.setId("chatList");
        chatList.setStyle("-fx-background-color: -resik-canvas; -fx-border-color: transparent;");
        VBox.setVgrow(chatList, Priority.ALWAYS);
        installBubbleCellFactory(chatList);

        HBox inputRow = new HBox(8);
        inputRow.setId("inputRow");
        inputRow.setPadding(new Insets(10, 20, 10, 20));
        inputRow.setStyle("-fx-background-color: -resik-surface-1; -fx-border-color: -resik-border-subtle; -fx-border-width: 1 0 0 0;");
        inputRow.setAlignment(Pos.CENTER);

        TextField msgField = Ui.textField("Pilih percakapan dulu...");
        msgField.setId("msgField");
        msgField.setDisable(true);
        HBox.setHgrow(msgField, Priority.ALWAYS);
        msgField.setOnAction(e -> doAdminSend(msgField));
        Button sendBtn = Ui.button("Kirim", "btn-primary", e -> doAdminSend(msgField));
        inputRow.getChildren().addAll(msgField, sendBtn);

        rightPanel.getChildren().addAll(chatHeaderBar, chatList, inputRow);
        chatRoot.getChildren().addAll(leftPanel, rightPanel);
        contentArea.getChildren().add(chatRoot);

        clientList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (isUpdatingClientList || newVal == null) return;
            String[] parts = newVal.split("\\|", -1);
            String uid = parts[0];
            String nama = clientNames.getOrDefault(uid, "User #" + uid);

            currentChatUserId = uid;
            msgField.setDisable(false);
            msgField.setPromptText("Ketik balasan...");
            chatName.setText(nama);
            chatStatus.setText("Online");
            chatAvatarInit.setText(nama.substring(0, 1).toUpperCase());

            clientHasUnread.put(uid, false);
            new Thread(() -> {
                loadChatMessagesAsync(uid);
                markMessagesRead(uid);
            }).start();
        });

        new Thread(() -> {
            loadClientListAsync(clientList);
            Platform.runLater(() -> {
                if (!clientList.getItems().isEmpty()) clientList.getSelectionModel().select(0);
            });
        }).start();

        connectChatWebSocket(statusDot, chatStatus);
    }

    private void installClientCellFactory(ListView<String> lv, double avatarR, double nameSz, double prevSz) {
        lv.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                    return;
                }
                String[] parts = item.split("\\|", -1);
                String uid = parts.length > 0 ? parts[0] : "?";
                String nama = parts.length > 1 ? parts[1] : "User #" + uid;
                String preview = parts.length > 2 ? parts[2] : "";
                String time = parts.length > 3 ? parts[3] : "";
                boolean unread = parts.length > 4 && "1".equals(parts[4]);

                HBox row = new HBox(10);
                row.setPadding(new Insets(10, 14, 10, 14));
                row.setAlignment(Pos.CENTER_LEFT);

                Circle avatar = new Circle(avatarR, Color.web(Theme.ACCENT_LIGHT));
                Label initial = new Label(nama.substring(0, 1).toUpperCase());
                initial.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: white;");
                StackPane avatarPane = new StackPane(avatar, initial);

                VBox textCol = new VBox(3);
                HBox.setHgrow(textCol, Priority.ALWAYS);
                Label nameLbl = new Label(nama);
                nameLbl.setStyle("-fx-font-size: " + nameSz + "px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
                Label previewLbl = new Label(preview);
                previewLbl.setStyle("-fx-font-size: " + prevSz + "px; -fx-text-fill: -resik-text-secondary;");
                textCol.getChildren().addAll(nameLbl, previewLbl);

                VBox rightCol = new VBox(5);
                rightCol.setAlignment(Pos.CENTER_RIGHT);
                Label timeLbl = new Label(time);
                timeLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: -resik-text-muted;");
                if (unread) {
                    Circle badge = new Circle(8, Color.web("#22C55E"));
                    Label badgeLbl = new Label("•");
                    badgeLbl.setStyle("-fx-font-size: 9px; -fx-text-fill: white;");
                    rightCol.getChildren().addAll(timeLbl, new StackPane(badge, badgeLbl));
                } else {
                    rightCol.getChildren().add(timeLbl);
                }

                row.getChildren().addAll(avatarPane, textCol, rightCol);
                setGraphic(row);
                setText(null);
                setStyle("-fx-background-color: " + (isSelected() ? "-resik-hover" : "-resik-surface-1")
                        + "; -fx-border-color: -resik-border-subtle; -fx-border-width: 0 0 1 0;");
            }
        });
    }

    private void installBubbleCellFactory(ListView<HBox> lv) {
        lv.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(HBox item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic((empty || item == null) ? null : item);
                setStyle("-fx-background-color: -resik-canvas; -fx-padding: 2 8;");
            }
        });
    }

    private void connectChatWebSocket(Label statusDot, Label chatStatus) {
        if (chatWsClient != null) { chatWsClient.disconnect(); chatWsClient = null; }

        chatWsClient = new ChatWebSocketClient(
                AppConfig.API_BASE_URL,
                msg -> Platform.runLater(() -> {
                    String type = String.valueOf(msg.getOrDefault("type", ""));
                    if ("NEW_MESSAGE".equals(type)) {
                        String msgUserId = msg.get("userId") != null ? String.valueOf(msg.get("userId")) : "";
                        String sender = String.valueOf(msg.getOrDefault("pengirim", ""));
                        String pesan = String.valueOf(msg.getOrDefault("pesan", ""));
                        String createdAt = msg.get("createdAt") != null ? String.valueOf(msg.get("createdAt")) : "";
                        String time = createdAt.length() > 16 ? createdAt.substring(11, 16) : createdAt;
                        clientPreviews.put(msgUserId, pesan.length() > 30 ? pesan.substring(0, 27) + "..." : pesan);
                        clientTimes.put(msgUserId, time);
                        if (!"ADMIN".equals(sender) && !msgUserId.equals(currentChatUserId)) clientHasUnread.put(msgUserId, true);
                        Toolkit.getDefaultToolkit().beep();
                        onIncomingPulse.run();
                        new Thread(() -> loadClientListAsync(findClientList())).start();
                        if (msgUserId.equals(currentChatUserId)) {
                            ListView<HBox> chatList = findChatBubbleList();
                            if (chatList != null) {
                                chatList.getItems().add(createChatBubble(pesan, time, "ADMIN".equals(sender)));
                                chatList.scrollTo(chatList.getItems().size() - 1);
                            }
                            if (!"ADMIN".equals(sender)) new Thread(() -> markMessagesRead(msgUserId)).start();
                        } else {
                            chatStatus.setText("Pesan baru dari " + clientNames.getOrDefault(msgUserId, "User #" + msgUserId));
                        }
                    }
                }),
                () -> Platform.runLater(() -> { statusDot.setStyle("-fx-font-size: 14px; -fx-text-fill: #22C55E;"); if (currentChatUserId != null) chatStatus.setText("Online"); }),
                () -> Platform.runLater(() -> { statusDot.setStyle("-fx-font-size: 14px; -fx-text-fill: #EF4444;"); chatStatus.setText("Menghubungkan..."); })
        );
        Thread wsThread = new Thread(() -> chatWsClient.connect(), "ws-chat");
        wsThread.setDaemon(true);
        wsThread.start();

        if (chatTimeline != null) chatTimeline.stop();
        chatTimeline = new Timeline(new KeyFrame(Duration.seconds(15), e -> {
            if (chatPollingInProgress.compareAndSet(false, true)) {
                new Thread(() -> {
                    try {
                        loadClientListAsync(findClientList());
                        if (currentChatUserId != null) loadChatMessagesAsync(currentChatUserId);
                    } finally {
                        chatPollingInProgress.set(false);
                    }
                }).start();
            }
        }));
        chatTimeline.setCycleCount(Timeline.INDEFINITE);
        chatTimeline.play();
    }

    @SuppressWarnings("unchecked")
    private ListView<String> findClientList() {
        if (popupClientList != null) return popupClientList;
        return ctx.contentArea().getChildren().stream()
                .filter(n -> n instanceof HBox).map(n -> (HBox) n)
                .flatMap(hb -> hb.getChildren().stream())
                .filter(n -> n instanceof VBox).map(n -> (VBox) n)
                .flatMap(vb -> vb.getChildren().stream())
                .filter(n -> n instanceof ListView && "clientList".equals(n.getId()))
                .findFirst().map(n -> (ListView<String>) n).orElse(null);
    }

    @SuppressWarnings("unchecked")
    private void loadClientListAsync(ListView<String> clientList) {
        try {
            List<Map<String, Object>> latestChats = ApiClient.getList("/chat/latest");
            ObservableList<String> items = FXCollections.observableArrayList();
            for (Map<String, Object> m : latestChats) {
                String userId;
                String userDisplay;
                Object userObj = m.get("user");
                if (userObj instanceof Map) {
                    Map<String, Object> um = (Map<String, Object>) userObj;
                    userId = String.valueOf(um.getOrDefault("id", m.get("userId")));
                    userDisplay = String.valueOf(um.getOrDefault("nama", "User #" + userId));
                } else {
                    userId = m.get("userId") != null ? String.valueOf(m.get("userId")) : "?";
                    userDisplay = "User #" + userId;
                }
                clientNames.put(userId, userDisplay);
                String sender = String.valueOf(m.getOrDefault("pengirim", "?"));
                String preview = String.valueOf(m.getOrDefault("pesan", ""));
                if (preview.length() > 30) preview = preview.substring(0, 27) + "...";
                String time = String.valueOf(m.getOrDefault("createdAt", ""));
                if (time.length() > 16) time = time.substring(11, 16);
                clientPreviews.put(userId, preview);
                clientTimes.put(userId, time);
                Boolean isRead = (Boolean) m.get("isRead");
                if ("USER".equals(sender) && (isRead == null || !isRead)) clientHasUnread.put(userId, true);
                items.add(userId + "|" + userDisplay + "|" + preview + "|" + time + "|" + (clientHasUnread.getOrDefault(userId, false) ? "1" : "0"));
            }
            Platform.runLater(() -> {
                if (clientList != null) {
                    isUpdatingClientList = true;
                    try {
                        int selIdx = clientList.getSelectionModel().getSelectedIndex();
                        clientList.getItems().setAll(items);
                        if (selIdx >= 0 && selIdx < items.size()) clientList.getSelectionModel().select(selIdx);
                    } finally {
                        isUpdatingClientList = false;
                    }
                }
                unreadCount = (int) clientHasUnread.values().stream().filter(Boolean::booleanValue).count();
                onUnreadChange.accept(unreadCount);
            });
        } catch (Exception e) {
            System.err.println("[Chat] loadClientListAsync error: " + e.getMessage());
        }
    }

    private void loadChatMessagesAsync(String userId) {
        ListView<HBox> chatList = findChatBubbleList();
        if (chatList == null) return;
        try {
            List<Map<String, Object>> messages = ApiClient.getList("/chat/" + userId);
            ObservableList<HBox> items = FXCollections.observableArrayList();
            for (Map<String, Object> m : messages) {
                String sender = String.valueOf(m.getOrDefault("pengirim", "?"));
                String pesan = String.valueOf(m.getOrDefault("pesan", ""));
                String time = String.valueOf(m.getOrDefault("createdAt", ""));
                if (time.length() > 16) time = time.substring(11, 16);
                items.add(createChatBubble(pesan, time, "ADMIN".equals(sender)));
            }
            Platform.runLater(() -> {
                chatList.setItems(items);
                if (!items.isEmpty()) chatList.scrollTo(items.size() - 1);
            });
        } catch (Exception e) {
            Platform.runLater(() -> {
                if (chatList.getItems() == null || chatList.getItems().isEmpty()) {
                    chatList.setItems(FXCollections.observableArrayList(createChatBubble("Gagal memuat pesan: " + e.getMessage(), "", false)));
                }
            });
        }
    }

    @SuppressWarnings("unchecked")
    private ListView<HBox> findChatBubbleList() {
        if (popupChatList != null) return popupChatList;
        return ctx.contentArea().getChildren().stream()
                .filter(n -> n instanceof HBox).map(n -> (HBox) n)
                .flatMap(hb -> hb.getChildren().stream())
                .filter(n -> n instanceof VBox).map(n -> (VBox) n)
                .flatMap(vb -> vb.getChildren().stream())
                .filter(n -> n instanceof ListView && "chatList".equals(n.getId()))
                .findFirst().map(n -> (ListView<HBox>) n).orElse(null);
    }

    private HBox createChatBubble(String pesan, String time, boolean fromAdmin) {
        HBox row = new HBox();
        row.setPadding(new Insets(6, 16, 6, 16));
        VBox bubble = new VBox(2);
        bubble.setMaxWidth(420);
        bubble.setPadding(new Insets(10, 14, 8, 14));

        Label msgLbl = new Label(pesan);
        msgLbl.setFont(Theme.font(14));
        msgLbl.setWrapText(true);
        msgLbl.setMaxWidth(380);

        HBox metaRow = new HBox();
        metaRow.setAlignment(Pos.CENTER_RIGHT);
        Label timeLbl = new Label(time);
        timeLbl.setFont(Theme.font(11));

        if (fromAdmin) {
            row.setAlignment(Pos.CENTER_RIGHT);
            bubble.setStyle("-fx-background-color: #006FEE; -fx-background-radius: 16 16 4 16;");
            msgLbl.setTextFill(Color.WHITE);
            timeLbl.setTextFill(Color.web("rgba(255,255,255,0.78)"));
            Label tick = new Label(" ✓✓");
            tick.setFont(Theme.font(11));
            tick.setTextFill(Color.web("#93C5FD"));
            metaRow.getChildren().addAll(timeLbl, tick);
        } else {
            row.setAlignment(Pos.CENTER_LEFT);
            bubble.setStyle("-fx-background-color: -resik-surface-2; -fx-border-color: -resik-border-default; -fx-border-width: 1; -fx-border-radius: 16 16 16 4; -fx-background-radius: 16 16 16 4;");
            msgLbl.setStyle("-fx-text-fill: -resik-text;");
            timeLbl.setStyle("-fx-text-fill: -resik-text-muted;");
            metaRow.getChildren().add(timeLbl);
        }

        bubble.getChildren().addAll(msgLbl, metaRow);
        row.getChildren().add(bubble);
        return row;
    }

    private void doAdminSend(TextField msgField) {
        String uid = currentChatUserId;
        String msg = msgField.getText().trim();
        if (uid == null || uid.isEmpty() || msg.isEmpty()) {
            CrudDialog.showInfo("Info", "Pilih percakapan dan ketik pesan.");
            return;
        }
        msgField.clear();
        new Thread(() -> {
            try {
                Map<String, Object> body = new HashMap<>();
                body.put("userId", Long.parseLong(uid));
                body.put("pengirim", "ADMIN");
                body.put("pesan", msg);
                ApiClient.post("/chat", body, Map.class);
                loadChatMessagesAsync(uid);
            } catch (Exception ex) {
                Platform.runLater(() -> CrudDialog.showInfo("Error", "Gagal kirim: " + ex.getMessage()));
            }
        }).start();
    }

    private void markMessagesRead(String userId) {
        try {
            ApiClient.put("/chat/" + userId + "/read", null, Void.class);
        } catch (Exception ignored) { }
    }
}
