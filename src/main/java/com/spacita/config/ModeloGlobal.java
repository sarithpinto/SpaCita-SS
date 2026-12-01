package com.spacita.config;

import com.spacita.model.Usuario;
import com.spacita.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.util.List;

/** Agrega a todas las vistas el usuario actual y su menú. */
@ControllerAdvice
public class ModeloGlobal {

    private final UsuarioRepository usuarios;
    private final Permisos permisos;

    public ModeloGlobal(UsuarioRepository usuarios, Permisos permisos) {
        this.usuarios = usuarios;
        this.permisos = permisos;
    }

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(Authentication auth) {
        if (auth == null) return null;
        return usuarios.findByCorreoIgnoreCase(auth.getName()).orElse(null);
    }

    @ModelAttribute("uriActual")
    public String uriActual(HttpServletRequest req) {
        return req.getRequestURI().substring(req.getContextPath().length());
    }

    @ModelAttribute("menu")
    public List<Modulo> menu(Authentication auth) {
        return auth == null ? List.of() : permisos.menu();
    }
}
