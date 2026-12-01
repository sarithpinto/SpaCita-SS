package com.spacita.controller;

import com.spacita.dto.UsuarioForm;
import com.spacita.excepcion.ReglaNegocioException;
import com.spacita.model.Rol;
import com.spacita.model.Usuario;
import com.spacita.repository.BitacoraRepository;
import com.spacita.repository.RolRepository;
import com.spacita.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** HU-03: el Administrador crea o edita usuarios con uno de los 10 roles. */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final BitacoraRepository bitacora;
    private final PasswordEncoder encoder;

    public UsuarioController(UsuarioRepository usuarios, RolRepository roles,
                             BitacoraRepository bitacora, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.bitacora = bitacora;
        this.encoder = encoder;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarios.findAllByOrderByRolIdAscNombreAsc());
        model.addAttribute("roles", roles.findAll());
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new UsuarioForm());
        model.addAttribute("roles", roles.findAll());
        return "usuarios/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("form", UsuarioForm.de(usuarios.findById(id).orElseThrow()));
        model.addAttribute("roles", roles.findAll());
        return "usuarios/form";
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardar(@Valid @ModelAttribute("form") UsuarioForm f, BindingResult br,
                          Model model, RedirectAttributes ra) {
        model.addAttribute("roles", roles.findAll());
        if (br.hasErrors()) return "usuarios/form";
        try {
            Usuario u = f.getId() == null ? new Usuario()
                    : usuarios.findById(f.getId()).orElseThrow(() -> new ReglaNegocioException("Usuario no existe"));
            String correo = f.getCorreo().trim().toLowerCase();

            // 1. Validaciones (antes de tocar el usuario)
            usuarios.findByCorreoIgnoreCase(correo).ifPresent(otro -> {
                if (!otro.getId().equals(u.getId())) throw new ReglaNegocioException("Ya existe un usuario con ese correo");
            });
            boolean nuevo = u.getId() == null;
            boolean cambiaClave = f.getPassword() != null && !f.getPassword().isBlank();
            if ((nuevo && !cambiaClave) || (cambiaClave && f.getPassword().length() < 8)) {
                throw new ReglaNegocioException("La contraseña debe tener al menos 8 caracteres");
            }
            Rol rol = roles.findById(f.getRolId()).orElseThrow(() -> new ReglaNegocioException("Rol no válido"));

            // 2. Guardar
            u.setNombre(f.getNombre().trim());
            u.setCorreo(correo);
            u.setRol(rol);
            if (cambiaClave) u.setPassword(encoder.encode(f.getPassword()));
            usuarios.save(u);
            bitacora.exito(nuevo ? "CREAR_USUARIO" : "EDITAR_USUARIO", correo + " con rol " + rol.getNombre());
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return "usuarios/form";
        }
        ra.addFlashAttribute("ok", "Usuario guardado");
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/estado")
    @Transactional
    public String cambiarEstado(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Usuario u = usuarios.findById(id).orElse(null);
        if (u == null) {
            ra.addFlashAttribute("error", "Usuario no existe");
        } else if (u.getCorreo().equalsIgnoreCase(auth.getName())) {
            ra.addFlashAttribute("error", "No puedes desactivar tu propia cuenta");
        } else {
            u.setActivo(!u.isActivo());
            usuarios.save(u);
            bitacora.exito(u.isActivo() ? "ACTIVAR_USUARIO" : "DESACTIVAR_USUARIO", u.getCorreo());
            ra.addFlashAttribute("ok", "Estado actualizado");
        }
        return "redirect:/usuarios";
    }
}
