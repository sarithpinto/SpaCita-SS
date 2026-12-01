package com.spacita.repository;

import com.spacita.model.Cabina;
import com.spacita.model.EstadoCabina;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CabinaRepository extends JpaRepository<Cabina, Long> {
    List<Cabina> findAllByOrderByNombre();
    List<Cabina> findByEstadoOrderByNombre(EstadoCabina estado);
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
