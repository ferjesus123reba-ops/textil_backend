package com.textil.asistente.repository;

import com.textil.asistente.model.Derivacion;
import com.textil.asistente.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DerivacionRepository extends JpaRepository<Derivacion, Long> {
    List<Derivacion> findAllByOrderByCreadoEnDesc();
    List<Derivacion> findByEstadoOrderByCreadoEnDesc(String estado);
    long countByEstado(String estado);

    /** Consultas derivadas de un usuario (vista "Mis consultas derivadas"). */
    List<Derivacion> findByConsultaUsuarioOrderByCreadoEnDesc(Usuario usuario);

    @Query("select d from Derivacion d where d.consulta.usuario = :u and d.estado = 'ATENDIDA' "
            + "and (d.vistoSolicitante is null or d.vistoSolicitante = false) order by d.atendidoEn desc")
    List<Derivacion> respuestasNoVistas(Usuario u);

    /** Respuestas que el responsable autorizo como conocimiento (RF04). */
    List<Derivacion> findByEstadoAndCompartidaTrue(String estado);
}
