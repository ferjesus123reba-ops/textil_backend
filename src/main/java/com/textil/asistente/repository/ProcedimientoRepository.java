package com.textil.asistente.repository;

import com.textil.asistente.model.Procedimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProcedimientoRepository extends JpaRepository<Procedimiento, Long> {
    List<Procedimiento> findByNivelAccesoGreaterThanEqualOrderByCodigo(Integer nivel);
    boolean existsByCodigo(String codigo);
}
