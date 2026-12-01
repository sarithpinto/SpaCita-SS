package com.spacita.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.List;

/** Se usa desde Thymeleaf: ${@permisos.puedeEditar('CLIENTES')} */
@Component("permisos")
public class Permisos {

    public String rolActual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || a.getAuthorities().isEmpty()) return "";
        return a.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }

    public boolean puedeEditar(String modulo) {
        return Modulo.valueOf(modulo).puedeEditar(rolActual());
    }

    public List<Modulo> menu() {
        String rol = rolActual();
        return Arrays.stream(Modulo.values()).filter(m -> m.puedeVer(rol)).toList();
    }
}
