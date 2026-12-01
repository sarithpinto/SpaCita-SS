package com.spacita.dto;

import com.spacita.model.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class UsuarioForm {
    private Long id;
    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;
    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Correo no válido")
    private String correo;
    private String password;
    @NotNull(message = "Selecciona un rol")
    private Long rolId;

    public static UsuarioForm de(Usuario u) {
        UsuarioForm f = new UsuarioForm();
        f.id = u.getId(); f.nombre = u.getNombre(); f.correo = u.getCorreo(); f.rolId = u.getRol().getId();
        return f;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Long getRolId() { return rolId; }
    public void setRolId(Long rolId) { this.rolId = rolId; }
}
