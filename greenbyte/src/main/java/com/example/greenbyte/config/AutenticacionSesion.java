package com.example.greenbyte.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

@Component
public class AutenticacionSesion {
    private final HttpSessionSecurityContextRepository contextos;

    public AutenticacionSesion(HttpSessionSecurityContextRepository contextos) {
        this.contextos = contextos;
    }

    public void guardar(String correo, String rol, HttpServletRequest request, HttpServletResponse response) {
        var permisos = rol == null ? AuthorityUtils.NO_AUTHORITIES
                : AuthorityUtils.createAuthorityList("ROLE_" + rol);
        var autenticacion = UsernamePasswordAuthenticationToken.authenticated(correo, null, permisos);
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacion);
        SecurityContextHolder.setContext(contexto);
        contextos.saveContext(contexto, request, response);
    }
}
