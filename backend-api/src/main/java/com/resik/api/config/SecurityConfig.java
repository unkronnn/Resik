package com.resik.api.config;

import com.resik.api.security.JsonErrorWriter;
import com.resik.api.security.JwtAuthFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final List<String> allowedOrigins;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter, @Value("${cors.allowed-origins:}") String allowedOrigins) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Filter hanya berjalan di dalam rantai Spring Security, bukan dua kali lewat servlet container. */
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> matikanRegistrasiGanda(JwtAuthFilter filter) {
        FilterRegistrationBean<JwtAuthFilter> bean = new FilterRegistrationBean<>(filter);
        bean.setEnabled(false);
        return bean;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) ->
                        JsonErrorWriter.write(res, 401, "Sesi tidak valid atau sudah berakhir. Silakan login kembali.", "BELUM_LOGIN"))
                .accessDeniedHandler((req, res, ex) ->
                        JsonErrorWriter.write(res, 403, "Akses ditolak: hak akses tidak mencukupi", "AKSES_DITOLAK")))
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register", "/api/auth/lupa-password", "/api/auth/google").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/google/nonce", "/api/pengaturan/publik", "/privasi", "/hapus-akun", "/pembayaran/selesai").permitAll()
                // Pengirimnya dibuktikan lewat tanda tangan Midtrans, bukan token login.
                .requestMatchers(HttpMethod.POST, "/api/pembayaran/midtrans").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/lokasi/all").hasAnyRole("ADMIN", "PETUGAS")
                .requestMatchers(HttpMethod.GET, "/api/sampah", "/api/sampah/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/lokasi", "/api/lokasi/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/edukasi", "/api/edukasi/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/leaderboard").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/laporan/lingkungan").permitAll()
                // Handshake WebSocket diautentikasi oleh ChatHandshakeInterceptor
                .requestMatchers("/ws/chat").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
