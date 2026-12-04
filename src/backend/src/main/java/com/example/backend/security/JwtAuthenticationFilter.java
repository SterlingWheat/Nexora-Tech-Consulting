package com.example.backend.security;

import com.example.backend.model.Rol;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import com.example.backend.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final VoluntarioRepository voluntarioRepository;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
        this.usuarioRepository = null;
        this.voluntarioRepository = null;
    }

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsuarioRepository usuarioRepository,
            VoluntarioRepository voluntarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
        this.voluntarioRepository = voluntarioRepository;
    }

    @Autowired
    public JwtAuthenticationFilter(
            JwtService jwtService,
            ObjectProvider<UsuarioRepository> usuarioRepositoryProvider,
            ObjectProvider<VoluntarioRepository> voluntarioRepositoryProvider) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepositoryProvider != null
                ? usuarioRepositoryProvider.getIfAvailable()
                : null;
        this.voluntarioRepository = voluntarioRepositoryProvider != null
                ? voluntarioRepositoryProvider.getIfAvailable()
                : null;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!authorization.startsWith("Bearer ")) {
            rechazar(response);
            return;
        }

        Claims claims;
        Rol rol;
        String email;
        try {
            claims = jwtService.parsearClaims(authorization.substring(7).trim());
            email = claims.getSubject();
            String rolClaim = claims.get("rol", String.class);
            if (email == null || email.isBlank() || rolClaim == null || rolClaim.isBlank()) {
                rechazar(response);
                return;
            }
            rol = Rol.valueOf(rolClaim);
        } catch (JwtException | IllegalArgumentException exception) {
            SecurityContextHolder.clearContext();
            rechazar(response);
            return;
        }

        if (!esCuentaYVoluntarioHabilitados(email, rol)) {
            SecurityContextHolder.clearContext();
            rechazar(response);
            return;
        }

        var authentication = new UsernamePasswordAuthenticationToken(
                email,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol.name())));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private boolean esCuentaYVoluntarioHabilitados(String email, Rol rol) {
        if (usuarioRepository == null) {
            return true;
        }
        return usuarioRepository.findByEmail(email)
                .map(usuario -> {
                    if (!Boolean.TRUE.equals(usuario.getActivo())) {
                        return false;
                    }
                    if (rol == Rol.VOLUNTARIO && voluntarioRepository != null && usuario.getIdUsuario() != null) {
                        return voluntarioRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                                .map(vol -> !Voluntario.ESTADO_FINALIZADO.equalsIgnoreCase(vol.getEstado()))
                                .orElse(true);
                    }
                    return true;
                })
                .orElse(true);
    }

    private void rechazar(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"No autorizado\"}");
    }
}