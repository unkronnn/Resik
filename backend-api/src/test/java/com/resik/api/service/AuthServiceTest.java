package com.resik.api.service;

import com.resik.api.dto.AuthDtos.*;
import com.resik.api.entity.Admin;
import com.resik.api.repository.UserRepository;
import com.resik.api.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(userRepository, passwordEncoder, jwtUtil);
    }

    @Test
    void register_menolakPayloadNullAtauFieldWajibKosong() {
        assertThrows(IllegalArgumentException.class, () -> service.register(null));
        assertThrows(IllegalArgumentException.class,
                () -> service.register(new RegisterRequest("", "user@resik.id", "secret123", "", "", "MASYARAKAT")));
        assertThrows(IllegalArgumentException.class,
                () -> service.register(new RegisterRequest("Budi", "   ", "secret123", "", "", "MASYARAKAT")));
        assertThrows(IllegalArgumentException.class,
                () -> service.register(new RegisterRequest("Budi", "user@resik.id", "", "", "", "MASYARAKAT")));
        verifyNoInteractions(userRepository);
    }

    @Test
    void register_menolakFormatEmailSalahDanPasswordTerlaluPendek() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register(new RegisterRequest("Budi", "bukan-email", "secret123", "", "", "MASYARAKAT")));
        assertThrows(IllegalArgumentException.class,
                () -> service.register(new RegisterRequest("Budi", "budi@resik.id", "123", "", "", "MASYARAKAT")));
        verifyNoInteractions(userRepository);
    }

    @Test
    void login_menolakInputKosongAtauNull() {
        assertThrows(IllegalArgumentException.class, () -> service.login(null));
        assertThrows(IllegalArgumentException.class, () -> service.login(new LoginRequest("", "admin123")));
        assertThrows(IllegalArgumentException.class, () -> service.login(new LoginRequest("admin@resik.id", "")));
        verifyNoInteractions(userRepository);
    }

    @Test
    void login_berhasilUntukKredensialValidDanTolakPasswordSalah() {
        Admin admin = new Admin();
        admin.setId(1L);
        admin.setNama("Admin Resik");
        admin.setEmail("admin2@resik.id");
        admin.setPassword("$2a$10$hashed");

        when(userRepository.findByEmail("admin2@resik.id")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("admin123", "$2a$10$hashed")).thenReturn(true);
        when(passwordEncoder.matches("salah", "$2a$10$hashed")).thenReturn(false);
        when(jwtUtil.generateToken(1L, "admin2@resik.id", "ADMIN", 0)).thenReturn("jwt-token");

        AuthResponse ok = service.login(new LoginRequest("admin2@resik.id", "admin123"));
        assertEquals("jwt-token", ok.token());
        assertEquals("ADMIN", ok.role());

        assertThrows(RuntimeException.class, () -> service.login(new LoginRequest("admin2@resik.id", "salah")));
    }
}
