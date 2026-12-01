package com.spacita.excepcion;

/** Error de validación de una regla de negocio; el mensaje se muestra al usuario. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
