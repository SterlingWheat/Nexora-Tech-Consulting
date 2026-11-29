package com.example.backend.aspect;

import com.example.backend.dto.LoginRequest;
import com.example.backend.service.AuditoriaService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditoriaAspect {

    private final AuditoriaService auditoriaService;

    // Interceptar métodos que modifiquen estado (POST, PUT, DELETE) en cualquier controlador
    @Pointcut("within(com.example.backend.controller..*) && " +
              "(@annotation(org.springframework.web.bind.annotation.PostMapping) || " +
              "@annotation(org.springframework.web.bind.annotation.PutMapping) || " +
              "@annotation(org.springframework.web.bind.annotation.DeleteMapping))")
    public void operacionesSensibles() {}

    // Interceptar específicamente los intentos de inicio de sesión
    @Pointcut("execution(* com.example.backend.controller.AuthController.login(..))")
    public void loginOperation() {}

    @AfterReturning("operacionesSensibles() && !loginOperation()")
    public void registrarOperacionExitosa(JoinPoint joinPoint) {
        String accion = "EXITO: " + joinPoint.getSignature().getName();
        String detalle = "Operación en " + joinPoint.getSignature().getDeclaringType().getSimpleName();
        guardarAuditoria(obtenerUsuarioAutenticado(), accion, detalle);
    }

    @AfterThrowing(pointcut = "operacionesSensibles() && !loginOperation()", throwing = "ex")
    public void registrarOperacionFallida(JoinPoint joinPoint, Throwable ex) {
        String accion = "FALLO: " + joinPoint.getSignature().getName();
        String detalle = "Error: " + ex.getMessage();
        guardarAuditoria(obtenerUsuarioAutenticado(), accion, detalle);
    }

    @AfterReturning("loginOperation()")
    public void registrarLoginExitoso(JoinPoint joinPoint) {
        String usuario = extraerUsuarioDeLogin(joinPoint);
        guardarAuditoria(usuario, "LOGIN_EXITOSO", "Inicio de sesión correcto");
    }

    @AfterThrowing(pointcut = "loginOperation()", throwing = "ex")
    public void registrarLoginFallido(JoinPoint joinPoint, Throwable ex) {
        String usuario = extraerUsuarioDeLogin(joinPoint);
        guardarAuditoria(usuario, "LOGIN_FALLIDO", "Intento fallido: " + ex.getMessage());
    }

    private String extraerUsuarioDeLogin(JoinPoint joinPoint) {
        for (Object arg : joinPoint.getArgs()) {
            if (arg instanceof LoginRequest request) {
                return request.getEmail();
            }
        }
        return "Desconocido";
    }

    private String obtenerUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            return auth.getName(); // Retorna el email o username autenticado
        }
        return "Sistema/Anónimo";
    }

    private void guardarAuditoria(String usuario, String accion, String detalle) {
        String ip = "Desconocida";
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }
        }
        
        auditoriaService.registrar(usuario, accion, ip, detalle);
    }
}