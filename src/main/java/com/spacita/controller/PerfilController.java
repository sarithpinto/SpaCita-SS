package com.spacita.controller;

import com.spacita.model.Cliente;
import com.spacita.model.Usuario;
import com.spacita.repository.ClienteRepository;
import com.spacita.repository.UsuarioRepository;
import com.spacita.repository.BitacoraRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** HU-08: el cliente edita su propio perfil (y solo el suyo). */
@Controller
@RequestMapping("/mi-perfil")
public class PerfilController {

    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;

    public PerfilController(ClienteRepository clientes, UsuarioRepository usuarios, BitacoraRepository bitacora) {
        this.clientes = clientes;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
    }

    @GetMapping
    public String ver(Authentication auth, Model model) {
        model.addAttribute("cliente", miCliente(auth));
        return "perfil/form";
    }

    @PostMapping
    @Transactional
    public String guardar(@Valid @ModelAttribute("cliente") Cliente form, BindingResult br,
                          Authentication auth, RedirectAttributes ra) {
        Cliente c = miCliente(auth);   // se ignora cualquier id enviado: siempre es el propio
        boolean repetido = form.getDocumento() != null && (c.getId() == null ? clientes.existsByDocumento(form.getDocumento())
                : clientes.existsByDocumentoAndIdNot(form.getDocumento(), c.getId()));
        if (repetido) {
            br.rejectValue("documento", "dup", "Ese documento ya está registrado");
        }
        if (br.hasErrors()) return "perfil/form";
        c.setNombres(form.getNombres().trim());
        c.setDocumento(form.getDocumento());
        c.setTelefono(form.getTelefono());
        c.setFechaNacimiento(form.getFechaNacimiento());
        c.getUsuario().setNombre(c.getNombres());
        clientes.save(c);
        bitacora.exito("EDITAR_PERFIL", c.getNombres());
        ra.addFlashAttribute("ok", "Perfil actualizado");
        return "redirect:/mi-perfil";
    }

    private Cliente miCliente(Authentication auth) {
        Usuario u = usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow();
        return clientes.findByUsuario(u).orElseGet(() -> {
            Cliente nuevo = new Cliente();
            nuevo.setUsuario(u);
            nuevo.setNombres(u.getNombre());
            nuevo.setCorreo(u.getCorreo());
            return nuevo;
        });
    }
}
