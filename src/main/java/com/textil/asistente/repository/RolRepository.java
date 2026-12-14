package com.textil.asistente.repository;

import com.textil.asistente.model.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Long> {
    Optional<Rol> findByCodigo(String codigo);
    List<Rol> findAllByOrderByNivelAsc();
}
