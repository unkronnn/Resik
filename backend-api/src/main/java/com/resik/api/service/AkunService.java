package com.resik.api.service;

import com.resik.api.dto.AuthDtos.AkunRequest;
import com.resik.api.entity.Admin;
import com.resik.api.entity.Masyarakat;
import com.resik.api.entity.Petugas;
import com.resik.api.entity.User;
import com.resik.api.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/** Aturan akun yang dipakai bersama oleh pendaftaran, profil, dan pengelolaan user oleh admin. */
@Service
public class AkunService {

    public static final int PASSWORD_MIN = 8;
    /** BCrypt hanya memproses 72 byte pertama. */
    private static final int PASSWORD_MAX = 72;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELP = Pattern.compile("^[0-9+()\\- ]{0,20}$");
    private static final Pattern USERNAME = Pattern.compile("^[a-z][a-z0-9._]{2,29}$");
    private static final String HURUF_ACAK = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final AuditLogService auditLog;
    private final SecureRandom random = new SecureRandom();

    public AkunService(UserRepository userRepo, PasswordEncoder encoder, AuditLogService auditLog) {
        this.userRepo = userRepo;
        this.encoder = encoder;
        this.auditLog = auditLog;
    }

    public static String validasiEmail(String email) {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Email wajib diisi");
        String normal = email.trim().toLowerCase();
        if (normal.length() > 255 || !EMAIL.matcher(normal).matches()) {
            throw new IllegalArgumentException("Format email tidak valid");
        }
        return normal;
    }

    public static String validasiPassword(String password) {
        if (password == null || password.isBlank()) throw new IllegalArgumentException("Password wajib diisi");
        if (password.length() < PASSWORD_MIN) {
            throw new IllegalArgumentException("Password minimal " + PASSWORD_MIN + " karakter");
        }
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > PASSWORD_MAX) {
            throw new IllegalArgumentException("Password terlalu panjang (maksimal " + PASSWORD_MAX + " karakter)");
        }
        return password;
    }

    public static String validasiNama(String nama) {
        if (nama == null || nama.isBlank()) throw new IllegalArgumentException("Nama wajib diisi");
        if (nama.trim().length() > 100) throw new IllegalArgumentException("Nama maksimal 100 karakter");
        return nama.trim();
    }

    public static String validasiTelp(String telp) {
        if (telp == null || telp.isBlank()) return null;
        if (!TELP.matcher(telp.trim()).matches()) {
            throw new IllegalArgumentException("Nomor telepon hanya boleh berisi angka, spasi, +, -, dan maksimal 20 karakter");
        }
        return telp.trim();
    }

    /** Bentuk tunggal untuk login: 0812.., +62 812.., dan 62812.. dianggap sama. Null bila bukan nomor yang utuh. */
    public static String nomorLogin(String telp) {
        if (telp == null || !TELP.matcher(telp.trim()).matches()) return null;
        String angka = telp.replaceAll("[^0-9]", "");
        if (angka.startsWith("0")) angka = "62" + angka.substring(1);
        else if (angka.startsWith("8")) angka = "62" + angka;
        else if (angka.startsWith("620")) angka = "62" + angka.substring(3);
        return angka.matches("[1-9][0-9]{8,14}") ? angka : null;
    }

    /** Nomor hanya boleh menjadi pintu login untuk satu akun. */
    public static void pasangTelp(UserRepository repo, User user, String telp) {
        String rapi = validasiTelp(telp);
        String login = nomorLogin(rapi);
        // Akun lama bisa punya nomor kembar; selama nomornya tidak diganti, profilnya tetap bisa disimpan.
        if (!java.util.Objects.equals(login, nomorLogin(user.getNoTelp())) || (login != null && user.getId() == null)) {
            if (login != null && repo.findByTelpLogin(login).filter(x -> !x.getId().equals(user.getId())).isPresent()) {
                throw new IllegalStateException("Nomor ini sudah dipakai akun lain");
            }
            user.setTelpLogin(login);
        }
        user.setNoTelp(rapi);
    }

    public static void pasangUsername(UserRepository repo, User user, String username) {
        String rapi = username == null ? "" : username.trim().toLowerCase(java.util.Locale.ROOT);
        if (rapi.isEmpty()) {
            user.setUsername(null);
            return;
        }
        if (!USERNAME.matcher(rapi).matches()) {
            throw new IllegalArgumentException("Username 3 sampai 30 karakter, diawali huruf, hanya huruf, angka, titik, dan garis bawah");
        }
        if (repo.findByUsername(rapi).filter(x -> !x.getId().equals(user.getId())).isPresent()) {
            throw new IllegalStateException("Username sudah dipakai");
        }
        user.setUsername(rapi);
    }

    /** Kunci yang sama untuk semua cara menulis akun yang sama; dipakai juga oleh pembatas percobaan login. */
    public static String rapikanPengenal(String pengenal) {
        String s = pengenal == null ? "" : pengenal.trim().toLowerCase(java.util.Locale.ROOT);
        String nomor = s.contains("@") ? null : nomorLogin(s);
        return nomor != null ? nomor : s;
    }

    /** Mencari akun dari email, nomor WA, atau username. Ketiganya tidak mungkin tertukar karena bentuknya berbeda. */
    public static java.util.Optional<User> cari(UserRepository repo, String pengenal) {
        String asli = pengenal.trim();
        if (asli.contains("@")) return repo.findByEmail(asli).or(() -> repo.findFirstByEmailIgnoreCaseOrderByIdAsc(asli));
        String rapi = rapikanPengenal(asli);
        return Character.isDigit(rapi.isEmpty() ? 32 : rapi.charAt(0)) ? repo.findByTelpLogin(rapi) : repo.findByUsername(rapi);
    }

    public static String validasiAlamat(String alamat) {
        if (alamat == null || alamat.isBlank()) return null;
        if (alamat.trim().length() > 255) throw new IllegalArgumentException("Alamat maksimal 255 karakter");
        return alamat.trim();
    }

    public List<User> semua() {
        return userRepo.findAll(Sort.by("id"));
    }

    @Transactional
    public User buat(AkunRequest req) {
        if (req == null) throw new IllegalArgumentException("Data akun wajib diisi");
        String nama = validasiNama(req.nama());
        String email = validasiEmail(req.email());
        String password = validasiPassword(req.password());
        if (userRepo.existsByEmailIgnoreCase(email)) throw new IllegalStateException("Email sudah terdaftar");
        String role = req.role() == null || req.role().isBlank() ? "MASYARAKAT" : req.role().trim().toUpperCase();
        User user = switch (role) {
            case "MASYARAKAT" -> new Masyarakat();
            case "PETUGAS", "BANK_SAMPAH" -> new Petugas();
            case "ADMIN" -> new Admin();
            default -> throw new IllegalArgumentException("Role tidak dikenal: " + role);
        };
        user.setNama(nama);
        user.setEmail(email);
        user.setPassword(encoder.encode(password));
        // Password dibuatkan admin, jadi pemilik akun harus menggantinya sendiri.
        user.setWajibGantiPassword(true);
        isiData(user, req);
        User saved = userRepo.save(user);
        auditLog.record("Admin", "CREATE_USER", "Buat akun " + saved.getRole() + " " + saved.getEmail());
        return saved;
    }

    @Transactional
    public User ubah(Long id, AkunRequest req) {
        if (req == null) throw new IllegalArgumentException("Data akun wajib diisi");
        User user = ambil(id);
        user.setNama(validasiNama(req.nama()));
        String email = validasiEmail(req.email());
        if (!email.equalsIgnoreCase(user.getEmail())) {
            if (userRepo.existsByEmailIgnoreCase(email)) throw new IllegalStateException("Email sudah terdaftar");
            user.setEmail(email);
        }
        isiData(user, req);
        User saved = userRepo.save(user);
        auditLog.record("Admin", "UPDATE_USER", "Ubah akun #" + id + " (" + saved.getEmail() + ")");
        return saved;
    }

    private void isiData(User user, AkunRequest req) {
        user.setAlamat(validasiAlamat(req.alamat()));
        pasangTelp(userRepo, user, req.noTelp());
        // Aplikasi versi lama tidak mengirim username; jangan sampai terhapus.
        if (req.username() != null) pasangUsername(userRepo, user, req.username());
        user.setNip(kosongJadiNull(req.nip(), 50, "NIP"));
        user.setShift(kosongJadiNull(req.shift(), 50, "Shift"));
        user.setAreaTugas(kosongJadiNull(req.areaTugas(), 255, "Area tugas"));
    }

    @Transactional
    public User ubahStatus(Long id, boolean aktif, Long pelakuId) {
        User user = ambil(id);
        if (!aktif) {
            if (id.equals(pelakuId)) throw new IllegalStateException("Anda tidak bisa menonaktifkan akun sendiri");
            if ("ADMIN".equals(user.getRole()) && user.isAktif() && userRepo.countAdminAktif() <= 1) {
                throw new IllegalStateException("Minimal harus ada satu admin aktif");
            }
        }
        user.setAktif(aktif);
        User saved = userRepo.save(user);
        auditLog.record("Admin", "STATUS_USER", "Akun #" + id + " (" + user.getEmail() + ") -> " + (aktif ? "AKTIF" : "NONAKTIF"));
        return saved;
    }

    /** Membuat password sementara. Dikembalikan sekali ke admin dan tidak pernah disimpan dalam bentuk asli. */
    @Transactional
    public String resetPassword(Long id) {
        User user = ambil(id);
        StringBuilder sementara = new StringBuilder(12);
        for (int i = 0; i < 12; i++) sementara.append(HURUF_ACAK.charAt(random.nextInt(HURUF_ACAK.length())));
        user.setPassword(encoder.encode(sementara));
        user.setWajibGantiPassword(true);
        user.setTanpaPassword(false);
        user.setResetDimintaAt(null);
        user.setVersiToken(user.getVersiToken() + 1);
        userRepo.save(user);
        auditLog.record("Admin", "RESET_PASSWORD", "Reset password akun #" + id + " (" + user.getEmail() + ")");
        return sementara.toString();
    }

    @Transactional
    public User gantiPassword(Long userId, String lama, String baru) {
        User user = ambil(userId);
        if (!user.isTanpaPassword() && (lama == null || !encoder.matches(lama, user.getPassword()))) {
            throw new IllegalArgumentException("Password lama tidak sesuai");
        }
        validasiPassword(baru);
        if (encoder.matches(baru, user.getPassword())) {
            throw new IllegalArgumentException("Password baru harus berbeda dari password lama");
        }
        user.setPassword(encoder.encode(baru));
        user.setWajibGantiPassword(false);
        user.setTanpaPassword(false);
        user.setResetDimintaAt(null);
        user.setVersiToken(user.getVersiToken() + 1);
        User saved = userRepo.save(user);
        auditLog.record(user.getNama(), "GANTI_PASSWORD", "User #" + userId + " mengganti password");
        return saved;
    }

    /** Tidak memberi tahu pemanggil apakah akunnya terdaftar. */
    @Transactional
    public void mintaReset(String pengenal) {
        if (pengenal == null || pengenal.isBlank()) throw new IllegalArgumentException("Tulis email, nomor WA, atau username Anda");
        cari(userRepo, pengenal).filter(User::isAktif).ifPresent(u -> {
            u.setResetDimintaAt(LocalDateTime.now());
            userRepo.save(u);
        });
    }

    private User ambil(Long id) {
        return userRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
    }

    private static String kosongJadiNull(String s, int maks, String label) {
        if (s == null || s.isBlank()) return null;
        if (s.trim().length() > maks) throw new IllegalArgumentException(label + " maksimal " + maks + " karakter");
        return s.trim();
    }
}
