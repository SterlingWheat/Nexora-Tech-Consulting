package com.example.backend.service;

import com.example.backend.dto.LoginRequest;
import com.example.backend.exception.UsuarioInactivoException;
import com.example.backend.model.RolEntity;
import com.example.backend.model.Usuario;
import com.example.backend.model.Voluntario;
import com.example.backend.repository.UsuarioRepository;
import com.example.backend.repository.VoluntarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private UsuarioRepository usuarioRepository;
    private VoluntarioRepository voluntarioRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        voluntarioRepository = mock(VoluntarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        authService = new AuthService(usuarioRepository, voluntarioRepository, passwordEncoder, jwtService);
    }

    @Test
    void iniciaSesionConCredencialesValidas() {
        Usuario usuario = usuario(10, "{bcrypt}hash", true);
        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(10)).thenReturn(Optional.empty());
        when(passwordEncoder.matches("correcta", "{bcrypt}hash")).thenReturn(true);
        when(jwtService.generarToken("persona@example.com", "VOLUNTARIO")).thenReturn("jwt-firmado");

        var response = authService.iniciarSesion(
                loginRequest("persona@example.com", "correcta"));

        assertEquals("jwt-firmado", response.getToken());
        assertEquals("VOLUNTARIO", response.getRol());
    }

    @Test
    void iniciaSesionEnWebConRolAdministrador() {
        Usuario usuario = usuario(21, "{bcrypt}hash", true);
        usuario.setRol(new RolEntity(1, "ADMINISTRADOR"));
        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(21)).thenReturn(Optional.empty());
        when(passwordEncoder.matches("correcta", "{bcrypt}hash")).thenReturn(true);
        when(jwtService.generarToken("persona@example.com", "ADMINISTRADOR")).thenReturn("jwt-admin");

        var response = authService.iniciarSesion(
                loginRequest("persona@example.com", "correcta"));

        assertEquals("jwt-admin", response.getToken());
        assertEquals("ADMINISTRADOR", response.getRol());
    }

    @Test
    void rechazaUsuarioInexistenteConErrorGenerico() {
        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class,
                () -> authService.iniciarSesion(loginRequest("persona@example.com", "incorrecta")));
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void rechazaContrasenaIncorrectaConErrorGenerico() {
        Usuario usuario = usuario(10, "{bcrypt}hash", true);
        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(10)).thenReturn(Optional.empty());
        when(passwordEncoder.matches("incorrecta", "{bcrypt}hash")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.iniciarSesion(loginRequest("persona@example.com", "incorrecta")));
    }

    @Test
    void rechazaUsuarioInactivo() {
        Usuario usuario = usuario(10, "{bcrypt}hash", false);
        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.of(usuario));

        assertThrows(UsuarioInactivoException.class,
                () -> authService.iniciarSesion(loginRequest("persona@example.com", "correcta")));
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void rechazaVoluntarioConEstadoFinalizado() {
        Usuario usuario = usuario(10, "{bcrypt}hash", true);
        Voluntario voluntarioFinalizado = Voluntario.builder()
                .idVoluntario(5)
                .usuario(usuario)
                .estado(Voluntario.ESTADO_FINALIZADO)
                .build();

        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(10)).thenReturn(Optional.of(voluntarioFinalizado));

        assertThrows(UsuarioInactivoException.class,
                () -> authService.iniciarSesion(loginRequest("persona@example.com", "correcta")));
        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).generarToken(any(), any());
    }

    @Test
    void rechazaUsuariosQueNoSonVoluntariosEnAplicacionMovil() {
        Usuario usuario = usuario(21, "{bcrypt}hash", true);
        usuario.setRol(new RolEntity(1, "ADMINISTRADOR"));
        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(21)).thenReturn(Optional.empty());

        LoginRequest requestMovil = loginRequest("persona@example.com", "correcta");
        requestMovil.setPlataforma("MOVIL");

        BadCredentialsException exception = assertThrows(BadCredentialsException.class,
                () -> authService.iniciarSesion(requestMovil));

        assertEquals("Solo usuarios con rol Voluntario pueden acceder a la aplicación móvil.",
                exception.getMessage());
        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).generarToken(any(), any());
    }

    @Test
    void convierteContrasenaLegadaAlFormatoCodificadoDespuesDeUnLoginValido() {
        Usuario usuario = usuario(10, "contrasena-legada", true);
        when(usuarioRepository.findByEmail("persona@example.com")).thenReturn(Optional.of(usuario));
        when(voluntarioRepository.findByUsuarioIdUsuario(10)).thenReturn(Optional.empty());
        when(passwordEncoder.encode("contrasena-legada")).thenReturn("{bcrypt}hash-nuevo");
        when(jwtService.generarToken("persona@example.com", "VOLUNTARIO")).thenReturn("jwt-firmado");

        authService.iniciarSesion(loginRequest("persona@example.com", "contrasena-legada"));

        assertEquals("{bcrypt}hash-nuevo", usuario.getPassword());
        verify(usuarioRepository).save(usuario);
    }

    private Usuario usuario(Integer id, String password, boolean activo) {
        return Usuario.builder()
                .idUsuario(id)
                .email("persona@example.com")
                .password(password)
                .rol(new RolEntity(4, "VOLUNTARIO"))
                .estado(activo ? "ACTIVO" : "INACTIVO")
                .build();
    }

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }
}