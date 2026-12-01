package com.spacita.repository;

import com.spacita.model.Devolucion;
import com.spacita.model.EstadoDevolucion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {

    List<Devolucion> findAllByOrderBySolicitadaEnDesc();

    List<Devolucion> findByEstadoOrderBySolicitadaEnDesc(EstadoDevolucion estado);

    List<Devolucion> findByCitaIdOrderBySolicitadaEnAsc(Long citaId);

    boolean existsByCitaIdAndEstadoIn(Long citaId, Collection<EstadoDevolucion> estados);

    long countByEstado(EstadoDevolucion estado);

    List<Devolucion> findByEstadoAndEntregadaEnBetween(EstadoDevolucion estado, LocalDateTime desde, LocalDateTime hasta);

    List<Devolucion> findBySolicitadaEnBetweenOrderBySolicitadaEnDesc(LocalDateTime desde, LocalDateTime hasta);
}
