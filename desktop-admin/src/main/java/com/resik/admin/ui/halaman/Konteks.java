package com.resik.admin.ui.halaman;

import com.resik.admin.service.AuthService;

import java.util.function.Consumer;

/** Hal yang dibagi semua halaman: navigasi, pembaruan lencana, dan pusat pesan. */
public record Konteks(Consumer<String> buka, Runnable segarkanLencana, PusatChat chat, Consumer<String> gantiNama, Runnable gantiSandi) {
    boolean admin() { return AuthService.isAdmin(); }
}
