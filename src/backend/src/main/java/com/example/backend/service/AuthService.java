package com.example.backend.service;

import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.LoginResponse;
import com.example.backend.exception.UsuarioInactivoException;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Credenciales inválidas";
    private final UsuarioRepository usuarioRepository;
    private final VoluntarioRepository voluntarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this(usuarioRepository, null, passwordEncoder, jwtService);
    }

    @Autowired
    public AuthService(
            UsuarioRepository usuarioRepository,
            VoluntarioRepository voluntarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.voluntarioRepository = voluntarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public LoginResponse iniciarSesion(LoginRequest request) {
        if (request == null || request.getEmail() == null || request.getPassword() == null
                || request.getEmail().isBlank() || request.getPassword().isBlank()) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }

        String emailBuscado = request.getEmail().trim();
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(emailBuscado);

        if (usuarioOpt.isEmpty()) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }

        Usuario usuario = usuarioOpt.get();

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new UsuarioInactivoException("Usuario Inactivo. Tu cuenta ha sido deshabilitada.");
        }

        if (esVoluntarioFinalizado(usuario)) {
            throw new UsuarioInactivoException(
                    "Tu periodo de voluntariado finalizó y tu acceso al sistema está deshabilitado.");
        }

        String nombreRol = (usuario.getRol() != null && usuario.getRol().getNombre() != null)
                ? usuario.getRol().getNombre().trim().toUpperCase()
                : "";

        boolean esMovil = request.getPlataforma() != null
                && "MOVIL".equalsIgnoreCase(request.getPlataforma().trim());

        if (esMovil && !"VOLUNTARIO".equals(nombreRol)) {
            throw new BadCredentialsException(
                    "Solo usuarios con rol Voluntario pueden acceder a la aplicación móvil.");
        }

        if (!coincidePassword(request.getPassword(), usuario)) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }

        String token = jwtService.generarToken(usuario.getEmail(), nombreRol);
        return new LoginResponse(token, nombreRol);
    }

    private boolean esVoluntarioFinalizado(Usuario usuario) {
        if (voluntarioRepository == null || usuario.getIdUsuario() == null) {
            return false;
        }
        return voluntarioRepository.findByUsuarioIdUsuario(usuario.getIdUsuario())
                .map(vol -> Voluntario.ESTADO_FINALIZADO.equalsIgnoreCase(vol.getEstado()))
                .orElse(false);
    }

    private boolean coincidePassword(String rawPassword, Usuario usuario) {
        String storedPassword = usuario.getPassword();
        if (storedPassword == null) {
            return false;
        }
        if (storedPassword.startsWith("$2a$") || storedPassword.startsWith("$2b$") || storedPassword.startsWith("$2y$")) {
            return passwordEncoder.matches(rawPassword, storedPassword);
        }
        if (storedPassword.startsWith("{")) {
            return passwordEncoder.matches(rawPassword, storedPassword);
        }
        if (!storedPassword.equals(rawPassword)) {
            return false;
        }
        usuario.setPassword(passwordEncoder.encode(rawPassword));
        usuarioRepository.save(usuario);
        return true;
    }
}