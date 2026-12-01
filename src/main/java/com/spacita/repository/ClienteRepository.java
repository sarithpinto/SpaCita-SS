package com.spacita.repository;

import com.spacita.model.Cliente;
import com.spacita.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    List<Cliente> findAllByOrderByNombres();
    List<Cliente> findByNombresContainingIgnoreCaseOrDocumentoContainingOrderByNombres(String nombres, String documento);
    Optional<Cliente> findByUsuario(Usuario usuario);
    boolean existsByDocumento(String documento);
    boolean existsByDocumentoAndIdNot(String documento, Long id);
}
