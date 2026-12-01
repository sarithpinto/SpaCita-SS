package com.spacita.config;

import com.spacita.repository.BitacoraRepository;
import com.spacita.repository.UsuarioRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.util.List;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Inicio de sesión: busca el usuario por correo con el repositorio JPA. */
    @Bean
    public UserDetailsService userDetailsService(UsuarioRepository usuarios) {
        return correo -> usuarios.findByCorreoIgnoreCase(correo.trim())
                .map(u -> User.withUsername(u.getCorreo())
                        .password(u.getPassword())
                        .disabled(!u.isActivo())
                        .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol().getNombre())))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("No existe: " + correo));
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, BitacoraRepository bitacora) throws Exception {
        http.authorizeHttpRequests(auth -> {
            auth.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll();
            auth.requestMatchers(antMatcher("/"), antMatcher("/login"), antMatcher("/registro"), antMatcher("/recuperar"),
                    antMatcher("/restablecer"), antMatcher("/css/**"), antMatcher("/img/**"), antMatcher("/error")).permitAll();
            auth.requestMatchers(antMatcher("/inicio"), antMatcher("/acceso-denegado")).authenticated();

            // Reglas generadas desde el enum Modulo (mismo origen que el menú)
            for (Modulo m : Modulo.values()) {
                String base = m.getUrl();
                String[] ver = m.getVerRoles().toArray(String[]::new);
                String[] editar = m.getEditarRoles().toArray(String[]::new);
                if (editar.length > 0) {
                    auth.requestMatchers(antMatcher(HttpMethod.GET, base + "/nuevo"),
                            antMatcher(HttpMethod.GET, base + "/editar/**")).hasAnyRole(editar);
                    auth.requestMatchers(antMatcher(HttpMethod.POST, base),
                            antMatcher(HttpMethod.POST, base + "/**")).hasAnyRole(editar);
                } else {
                    auth.requestMatchers(antMatcher(HttpMethod.POST, base),
                            antMatcher(HttpMethod.POST, base + "/**")).denyAll();
                }
                auth.requestMatchers(antMatcher(base), antMatcher(base + "/**")).hasAnyRole(ver);
            }
            auth.anyRequest().denyAll();
        });

        http.formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("correo")
                .passwordParameter("password")
                .successHandler((req, res, authn) -> {
                    bitacora.registrar(authn.getName(), "INICIO_SESION",
                            "Inicio de sesión como " + authn.getAuthorities().iterator().next().getAuthority()
                                    .replace("ROLE_", ""), "EXITOSA");
                    res.sendRedirect(req.getContextPath() + "/inicio");
                })
                .failureHandler((req, res, ex) -> {
                    bitacora.registrar(String.valueOf(req.getParameter("correo")), "INICIO_SESION",
                            "Credenciales inválidas o cuenta inactiva", "RECHAZADA");
                    res.sendRedirect(req.getContextPath() + "/login?error");
                })
                .permitAll());

        http.logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessHandler((req, res, authn) -> {
                    if (authn != null) bitacora.registrar(authn.getName(), "CIERRE_SESION", null, "EXITOSA");
                    res.sendRedirect(req.getContextPath() + "/login?salio");
                }));

        http.exceptionHandling(ex -> ex.accessDeniedHandler(accessDeniedHandler(bitacora)));
        return http.build();
    }

    /** Toda acción rechazada queda en la bitácora (Definition of Done, punto 4). */
    private AccessDeniedHandler accessDeniedHandler(BitacoraRepository bitacora) {
        return (req, res, ex) -> {
            String usuario = req.getUserPrincipal() != null ? req.getUserPrincipal().getName() : "anónimo";
            bitacora.registrar(usuario, "ACCESO_DENEGADO", req.getMethod() + " " + req.getRequestURI(), "RECHAZADA");
            res.setStatus(403);
            req.getRequestDispatcher("/acceso-denegado").forward(req, res);
        };
    }
}
