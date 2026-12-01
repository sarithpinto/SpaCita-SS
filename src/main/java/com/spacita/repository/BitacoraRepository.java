package com.spacita.repository;

import com.spacita.model.Bitacora;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Solo permite guardar y consultar: la bitácora no se edita ni se borra
 * (además, un trigger en PostgreSQL lo impide).
 */
public interface BitacoraRepository extends Repository<Bitacora, Long> {

    Bitacora save(Bitacora b);

    long count();

    @Query("""
           SELECT b FROM Bitacora b
           WHERE LOWER(b.usuario) LIKE LOWER(CONCAT('%', :usuario, '%'))
             AND (:accion = '' OR b.accion = :accion)
             AND b.fechaHora BETWEEN :desde AND :hasta
           ORDER BY b.fechaHora DESC
           """)
    List<Bitacora> filtrar(@Param("usuario") String usuario, @Param("accion") String accion,
                           @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("SELECT DISTINCT b.accion FROM Bitacora b ORDER BY b.accion")
    List<String> acciones();

    // ------------------------------------------------------------------
    //  Atajos para registrar operaciones desde los controladores.
    //  REQUIRES_NEW: el registro queda guardado aunque la operación principal falle.
    // ------------------------------------------------------------------

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    default void registrar(String usuario, String accion, String detalle, String resultado) {
        save(new Bitacora(usuario == null ? "anónimo" : usuario, accion, detalle, resultado));
    }

    /** Operación exitosa hecha por el usuario de la sesión actual. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    default void exito(String accion, String detalle) {
        registrar(usuarioActual(), accion, detalle, "EXITOSA");
    }

    /** Operación rechazada (regla de negocio) del usuario de la sesión actual. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    default void rechazo(String accion, String detalle) {
        registrar(usuarioActual(), accion, detalle, "RECHAZADA");
    }

    private static String usuarioActual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a == null ? "anónimo" : a.getName();
    }
}
