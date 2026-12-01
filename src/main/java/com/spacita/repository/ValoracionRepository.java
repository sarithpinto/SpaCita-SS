package com.spacita.repository;

import com.spacita.model.Cliente;
import com.spacita.model.Valoracion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ValoracionRepository extends JpaRepository<Valoracion, Long> {

    Optional<Valoracion> findByCitaId(Long citaId);

    boolean existsByCitaId(Long citaId);

    /** Valoraciones anteriores del cliente: sirven para advertir alergias y contraindicaciones. */
    List<Valoracion> findByCitaClienteOrderByFechaHoraDesc(Cliente cliente);

    List<Valoracion> findByCitaIdIn(Collection<Long> citaIds);
}
