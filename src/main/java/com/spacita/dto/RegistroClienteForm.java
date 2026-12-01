package com.spacita.dto;

import jakarta.validation.constraints.*;

public class RegistroClienteForm {
    @NotBlank(message = "Los nombres son obligatorios")
    private String nombres;
    @NotBlank(message = "El documento es obligatorio")
    @Pattern(regexp = "\\d{6,12}", message = "El documento debe tener entre 6 y 12 dígitos")
    private String documento;
    @NotBlank(message = "El celular es obligatorio")
    @Pattern(regexp = "3\\d{9}", message = "El celular debe tener 10 dígitos y empezar por 3")
    private String telefono;
    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Correo no válido")
    private String correo;
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, message = "Mínimo 8 caracteres")
    private String password;
    @AssertTrue(message = "Debes aceptar el tratamiento de datos (Ley 1581 de 2012)")
    private boolean aceptaDatos;

    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isAceptaDatos() { return aceptaDatos; }
    public void setAceptaDatos(boolean aceptaDatos) { this.aceptaDatos = aceptaDatos; }
}
