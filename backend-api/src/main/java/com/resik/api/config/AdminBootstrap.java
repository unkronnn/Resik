package com.resik.api.config;

import com.resik.api.entity.Admin;
import com.resik.api.entity.User;
import com.resik.api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Membuat akun admin pertama dari ADMIN_EMAIL / ADMIN_PASSWORD. Akun admin yang sudah punya
 * password sah tidak disentuh, sehingga variabel ini aman dibiarkan terisi.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    /** Hash palsu dari V1: bukan BCrypt sah, sehingga akun itu tidak pernah bisa login. */
    private static final String HASH_PALSU_V1 = "$2a$10$NZ5Q3JkQ4JkQ4JkQ4JkQ4eQ4JkQ4JkQ4JkQ4JkQ4JkQ4JkQ4JkQ4";

    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdminBootstrap(UserRepository userRepo, PasswordEncoder encoder,
                          @Value("${resik.admin.email:}") String email,
                          @Value("${resik.admin.password:}") String password) {
        this.userRepo = userRepo;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase();
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isEmpty() || password.isEmpty()) return;
        if (password.length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD minimal 8 karakter");
        }
        User user = userRepo.findByEmail(email).orElse(null);
        if (user == null) {
            user = new Admin();
            user.setNama("Admin RESIK");
            user.setEmail(email);
        } else if (!HASH_PALSU_V1.equals(user.getPassword())) {
            return;
        }
        user.setPassword(encoder.encode(password));
        userRepo.save(user);
        log.info("Akun admin awal disiapkan dari ADMIN_EMAIL");
    }
}
