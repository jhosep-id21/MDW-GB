package com.example.greenbyte.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.SessionFlashMapManager;

@Configuration
public class SeguridadWeb {

    @Bean
    HttpSessionSecurityContextRepository contextosDeSesion() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, HttpSessionSecurityContextRepository contextos) throws Exception {
        http
                .securityContext(config -> config.securityContextRepository(contextos))
                .requestCache(cache -> cache.disable())
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/administrador", "/administrador/**").hasRole("ADMIN")
                        .requestMatchers("/gestor", "/gestor/**").hasRole("GESTOR")
                        .requestMatchers("/manual-byte", "/compras").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.POST, "/elegir-rol").authenticated()
                        .anyRequest().permitAll())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((request, response, excepcion) -> {
                            String ruta = request.getRequestURI().substring(request.getContextPath().length());
                            if ("GET".equals(request.getMethod())) {
                                String inicio = request.getContextPath() + "/";
                                if ("/manual-byte".equals(ruta)) {
                                    FlashMap aviso = new FlashMap();
                                    aviso.setTargetRequestPath(inicio);
                                    aviso.put("error", "Inicia sesión para acceder a Manual Byte.");
                                    new SessionFlashMapManager().saveOutputFlashMap(aviso, request, response);
                                }
                                response.setHeader("Cache-Control", "no-store");
                                response.sendRedirect(inicio);
                            } else {
                                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                            }
                        })
                        .accessDeniedHandler((request, response, excepcion) -> {
                            if ("GET".equals(request.getMethod()) && "/manual-byte".equals(request.getRequestURI().substring(request.getContextPath().length()))) {
                                response.sendRedirect(request.getContextPath() + "/elegir-rol");
                            } else {
                                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                            }
                        }))
                .logout(salida -> salida.logoutUrl("/cerrar-sesion").logoutSuccessUrl("/"));
        return http.build();
    }
}
