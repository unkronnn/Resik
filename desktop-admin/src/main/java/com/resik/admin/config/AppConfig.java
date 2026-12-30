package com.resik.admin.config;

public class AppConfig {
    /** Mode tanpa server, hanya dipakai pengujian autentikasi lokal. */
    public static final boolean DEMO_MODE = false;

    /** Urutan: -Dresik.api.url, variabel lingkungan RESIK_API_URL, lalu server bawaan. */
    public static final String API_BASE_URL = tanpaGarisMiring(System.getProperty("resik.api.url",
            System.getenv().getOrDefault("RESIK_API_URL", "https://resik.unkronnn.my.id/api")));

    public static volatile String authToken = null;
    public static volatile Long userId = null;
    public static volatile String userRole = null;
    public static volatile String userName = null;
    public static volatile String userEmail = null;

    /** Benar bila kata sandi dan data melewati jaringan tanpa enkripsi. */
    public static boolean koneksiTerbuka() {
        return API_BASE_URL.startsWith("http://")
                && !API_BASE_URL.startsWith("http://localhost") && !API_BASE_URL.startsWith("http://127.0.0.1");
    }

    private static String tanpaGarisMiring(String url) {
        String u = url.trim();
        return u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
    }
}
