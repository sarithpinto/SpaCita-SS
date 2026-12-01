package com.spacita.repository;

import com.spacita.model.EstadoTerapeuta;
import com.spacita.model.Terapeuta;
import com.spacita.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TerapeutaRepository extends JpaRepository<Terapeuta, Long> {
    List<Terapeuta> findAllByOrderByNombre();
    List<Terapeuta> findByEstadoAndServiciosIdOrderByNombre(EstadoTerapeuta estado, Long servicioId);
    Optional<Terapeuta> findByUsuario(Usuario usuario);
    boolean existsByDocumento(String documento);
    boolean existsByDocumentoAndIdNot(String documento, Long id);
}
