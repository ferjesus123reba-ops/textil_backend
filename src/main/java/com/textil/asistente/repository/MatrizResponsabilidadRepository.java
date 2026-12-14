package com.textil.asistente.repository;

import com.textil.asistente.model.MatrizResponsabilidad;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatrizResponsabilidadRepository extends JpaRepository<MatrizResponsabilidad, Long> {
    java.util.List<MatrizResponsabilidad> findAllByOrderByProcesoAscTipoIncidenciaAsc();
}
