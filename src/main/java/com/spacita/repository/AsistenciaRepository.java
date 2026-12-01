package com.spacita.repository;

import com.spacita.model.Asistencia;
import com.spacita.model.EstadoAsistencia;
import com.spacita.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** En filtrar(): usuarioId = 0 significa "todo el personal". */
public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {
    Optional<Asistencia> findByUsuarioAndFecha(Usuario usuario, LocalDate fecha);
    List<Asistencia> findTop10ByUsuarioOrderByFechaDesc(Usuario usuario);
    boolean existsByUsuarioIdAndFechaAndEstadoIn(Long usuarioId, LocalDate fecha, Collection<EstadoAsistencia> estados);
    long countByFecha(LocalDate fecha);

    @Query("""
           SELECT a FROM Asistencia a
           WHERE a.fecha BETWEEN :desde AND :hasta
             AND (:usuarioId = 0 OR a.usuario.id = :usuarioId)
             AND a.estado IN :estados
           ORDER BY a.fecha DESC, a.usuario.nombre ASC
           """)
    List<Asistencia> filtrar(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
                             @Param("usuarioId") long usuarioId, @Param("estados") Collection<EstadoAsistencia> estados);
}
