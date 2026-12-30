package com.resik.api.dto;

public class AuthDtos {

    /** Field role dari klien lama diabaikan: pendaftaran publik selalu menjadi MASYARAKAT. */
    public record RegisterRequest(
        String nama,
        String email,
        String password,
        String alamat,
        String noTelp,
        String role,
        String username
    ) {
        public RegisterRequest(String nama, String email, String password, String alamat, String noTelp, String role) {
            this(nama, email, password, alamat, noTelp, role, null);
        }
    }

    /** Field email boleh berisi email, username, atau nomor WA; namanya tetap demi aplikasi versi lama. */
    public record LoginRequest(
        String email,
        String password
    ) {}

    public record LupaPasswordRequest(String email) {}

    public record GoogleRequest(String idToken, String password) {}
    /** Pemilik akun membuktikan diri dengan password, atau token Google bila akunnya tanpa password. */
    public record HapusAkunRequest(String password, String idToken, String rekening) {}
    public record GantiPasswordRequest(String passwordLama, String passwordBaru) {}

    public record AuthResponse(
        String token,
        Long userId,
        String nama,
        String email,
        String role,
        boolean wajibGantiPassword
    ) {}

    /** Dipakai admin untuk membuat atau mengubah akun. Password hanya dibaca saat membuat akun. */
    public record AkunRequest(
        String nama,
        String email,
        String password,
        String role,
        String alamat,
        String noTelp,
        String nip,
        String shift,
        String areaTugas,
        String username
    ) {}
}
