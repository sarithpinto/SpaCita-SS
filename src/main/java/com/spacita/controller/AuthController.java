package com.spacita.controller;

import com.spacita.dto.RegistroClienteForm;
import com.spacita.model.Cliente;
import com.spacita.model.TokenRecuperacion;
import com.spacita.model.Usuario;
import com.spacita.repository.BitacoraRepository;
import com.spacita.repository.ClienteRepository;
import com.spacita.repository.RolRepository;
import com.spacita.repository.TokenRecuperacionRepository;
import com.spacita.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Controller
public class AuthController {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final ClienteRepository clientes;
    private final TokenRecuperacionRepository tokens;
    private final BitacoraRepository bitacora;
    private final PasswordEncoder encoder;

    public AuthController(UsuarioRepository usuarios, RolRepository roles, ClienteRepository clientes,
                          TokenRecuperacionRepository tokens, BitacoraRepository bitacora, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.clientes = clientes;
        this.tokens = tokens;
        this.bitacora = bitacora;
        this.encoder = encoder;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "auth/acceso-denegado";
    }

    // ---------- HU-08: registro de cliente (queda con rol CLIENTE) ----------
    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("form", new RegistroClienteForm());
        return "auth/registro";
    }

    @PostMapping("/registro")
    @Transactional
    public String registrar(@Valid @ModelAttribute("form") RegistroClienteForm form, BindingResult br,
                            Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return "auth/registro";
        String correo = form.getCorreo().trim().toLowerCase();
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            model.addAttribute("error", "Ese correo ya está registrado");
            return "auth/registro";
        }
        if (clientes.existsByDocumento(form.getDocumento())) {
            model.addAttribute("error", "Ese documento ya está registrado");
            return "auth/registro";
        }
        Usuario u = new Usuario();
        u.setNombre(form.getNombres().trim());
        u.setCorreo(correo);
        u.setPassword(encoder.encode(form.getPassword()));
        u.setRol(roles.findByNombre("CLIENTE").orElseThrow());
        usuarios.save(u);

        Cliente c = new Cliente();
        c.setUsuario(u);
        c.setNombres(u.getNombre());
        c.setDocumento(form.getDocumento());
        c.setTelefono(form.getTelefono());
        c.setCorreo(correo);
        clientes.save(c);
        bitacora.registrar(correo, "REGISTRO_CLIENTE", "Autorregistro de cliente", "EXITOSA");

        ra.addFlashAttribute("ok", "Cuenta creada. Ya puedes iniciar sesión.");
        return "redirect:/login";
    }

    // ---------- HU-02: recuperar contraseña ----------
    @GetMapping("/recuperar")
    public String recuperar() {
        return "auth/recuperar";
    }

    /**
     * Genera un enlace de recuperación válido 30 minutos.
     * No hay envío real de correos (fuera del alcance): el enlace se muestra en pantalla como "correo simulado".
     */
    @PostMapping("/recuperar")
    @Transactional
    public String enviarEnlace(@RequestParam String correo, HttpServletRequest req, Model model) {
        // Mismo mensaje exista o no el correo (no revelar qué cuentas existen)
        model.addAttribute("enviado", true);
        Usuario u = usuarios.findByCorreoIgnoreCase(correo.trim()).orElse(null);
        if (u == null || !u.isActivo()) {
            bitacora.registrar(correo, "RECUPERAR_CLAVE", "Correo no registrado o inactivo", "RECHAZADA");
            return "auth/recuperar";
        }
        TokenRecuperacion t = new TokenRecuperacion();
        t.setUsuario(u);
        t.setToken(UUID.randomUUID().toString().replace("-", ""));
        t.setExpiraEn(LocalDateTime.now().plusMinutes(30));
        tokens.save(t);
        bitacora.registrar(u.getCorreo(), "RECUPERAR_CLAVE", "Enlace de recuperación generado", "EXITOSA");

        String base = req.getRequestURL().toString().replace(req.getRequestURI(), req.getContextPath());
        model.addAttribute("enlace", base + "/restablecer?token=" + t.getToken());
        return "auth/recuperar";
    }

    @GetMapping("/restablecer")
    public String restablecer(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        model.addAttribute("valido", tokenVigente(token).isPresent());
        return "auth/restablecer";
    }

    @PostMapping("/restablecer")
    @Transactional
    public String guardarClave(@RequestParam String token, @RequestParam String password,
                               @RequestParam String confirmar, Model model, RedirectAttributes ra) {
        model.addAttribute("token", token);
        model.addAttribute("valido", true);
        if (!password.equals(confirmar)) {
            model.addAttribute("error", "Las contraseñas no coinciden");
            return "auth/restablecer";
        }
        Optional<TokenRecuperacion> vigente = tokenVigente(token);
        if (vigente.isEmpty()) {
            model.addAttribute("error", "El enlace venció o ya fue usado");
            return "auth/restablecer";
        }
        if (password.length() < 8) {
            model.addAttribute("error", "La contraseña debe tener al menos 8 caracteres");
            return "auth/restablecer";
        }
        TokenRecuperacion t = vigente.get();
        Usuario u = t.getUsuario();
        u.setPassword(encoder.encode(password));
        usuarios.save(u);
        t.setUsado(true);
        tokens.save(t);
        bitacora.registrar(u.getCorreo(), "RESTABLECER_CLAVE", null, "EXITOSA");

        ra.addFlashAttribute("ok", "Contraseña actualizada. Inicia sesión con la nueva.");
        return "redirect:/login";
    }

    private Optional<TokenRecuperacion> tokenVigente(String token) {
        return tokens.findByToken(token)
                .filter(t -> !t.isUsado() && t.getExpiraEn().isAfter(LocalDateTime.now()));
    }
}
