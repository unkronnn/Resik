package com.resik.api.security;

import com.resik.api.entity.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final TokenAuthService tokenAuth;

    public JwtAuthFilter(TokenAuthService tokenAuth) {
        this.tokenAuth = tokenAuth;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<User> found = tokenAuth.autentikasi(request.getHeader(HttpHeaders.AUTHORIZATION));
        if (found.isPresent()) {
            User user = found.get();
            if (user.isWajibGantiPassword() && !bolehSebelumGantiPassword(request)) {
                JsonErrorWriter.write(response, 403, "Password akun ini wajib diganti dulu sebelum melanjutkan.", "WAJIB_GANTI_PASSWORD");
                return;
            }
            var auth = new UsernamePasswordAuthenticationToken(user.getId(), user.getEmail(),
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(request, response);
    }

    private boolean bolehSebelumGantiPassword(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/api/profil/password") || path.equals("/api/user/me") || path.startsWith("/api/auth/");
    }
}
