package com.resik.api.controller;

import com.resik.api.dto.ChatDtos.SendRequest;
import com.resik.api.entity.Chat;
import com.resik.api.security.Akses;
import com.resik.api.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /** Pengirim ditentukan dari peran akun, bukan dari isi permintaan. */
    @PostMapping
    public ResponseEntity<Chat> send(@RequestBody SendRequest req, Authentication auth) {
        boolean staf = Akses.staf(auth);
        Long percakapan = staf ? req.userId() : Akses.userId(auth);
        if (percakapan == null) throw new IllegalArgumentException("Penerima pesan wajib diisi");
        return ResponseEntity.ok(chatService.sendMessage(percakapan, staf ? "ADMIN" : "USER", req.pesan()));
    }

    @GetMapping("/{userId}")
    public List<Chat> getMessages(@PathVariable Long userId, Authentication auth) {
        Akses.pastikanPemilikAtauStaf(auth, userId);
        return chatService.getMessages(userId);
    }

    /** Pesan terakhir tiap warga, untuk daftar percakapan di aplikasi desktop. */
    @GetMapping("/latest")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Chat> getLatestPerUser() {
        return chatService.getLatestPerUser();
    }

    @PutMapping("/{userId}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long userId, Authentication auth) {
        Akses.pastikanPemilikAtauStaf(auth, userId);
        chatService.markAsRead(userId, Akses.staf(auth) ? "USER" : "ADMIN");
        return ResponseEntity.ok().build();
    }
}
