package com.resik.admin.service;

/** Kesalahan dari server, dengan pesan yang sudah layak ditampilkan ke pengguna. */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String pesan) {
        super(pesan);
        this.status = status;
    }

    /** Kode HTTP, atau 0 bila server tidak bisa dihubungi. */
    public int status() {
        return status;
    }
}
