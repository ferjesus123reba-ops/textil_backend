package com.textil.asistente.security;

import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.UsuarioRepository;
import com.textil.asistente.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Lee "Authorization: Bearer <token>" y carga el usuario activo con su rol real (patron de sis-lab). */
@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            Claims claims = jwtUtil.leerClaims(header.substring(7));
            if (claims != null && claims.getSubject() != null) {
                usuarioRepository.findByUsername(claims.getSubject())
                        .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                        .ifPresent(this::autenticar);
            }
        }
        chain.doFilter(request, response);
    }

    private void autenticar(Usuario u) {
        var auth = new UsernamePasswordAuthenticationToken(u.getUsername(), null,
                List.of(new SimpleGrantedAuthority(u.getRol().getAuthority())));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
