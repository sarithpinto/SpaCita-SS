package com.spacita.controller;

import com.spacita.model.Cliente;
import com.spacita.repository.ClienteRepository;
import com.spacita.repository.BitacoraRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteRepository clientes;
    private final BitacoraRepository bitacora;

    public ClienteController(ClienteRepository clientes, BitacoraRepository bitacora) {
        this.clientes = clientes;
        this.bitacora = bitacora;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("clientes", q == null || q.isBlank() ? clientes.findAllByOrderByNombres()
                : clientes.findByNombresContainingIgnoreCaseOrDocumentoContainingOrderByNombres(q.trim(), q.trim()));
        return "clientes/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new Cliente());
        return "clientes/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("cliente", clientes.findById(id).orElseThrow());
        return "clientes/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cliente") Cliente form, BindingResult br, RedirectAttributes ra) {
        boolean repetido = form.getDocumento() != null && (form.getId() == null ? clientes.existsByDocumento(form.getDocumento())
                : clientes.existsByDocumentoAndIdNot(form.getDocumento(), form.getId()));
        if (repetido) br.rejectValue("documento", "dup", "Ya existe un cliente con ese documento");
        if (br.hasErrors()) return "clientes/form";

        Cliente c = form.getId() == null ? new Cliente() : clientes.findById(form.getId()).orElseThrow();
        c.setNombres(form.getNombres().trim());
        c.setDocumento(form.getDocumento());
        c.setTelefono(form.getTelefono());
        c.setCorreo(form.getCorreo().trim().toLowerCase());
        c.setFechaNacimiento(form.getFechaNacimiento());
        clientes.save(c);
        bitacora.exito(form.getId() == null ? "CREAR_CLIENTE" : "EDITAR_CLIENTE", c.getNombres());
        ra.addFlashAttribute("ok", "Cliente guardado");
        return "redirect:/clientes";
    }
}
