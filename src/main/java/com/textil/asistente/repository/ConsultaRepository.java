package com.textil.asistente.repository;

import com.textil.asistente.model.Consulta;
import com.textil.asistente.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {
    List<Consulta> findTop200ByOrderByCreadoEnDesc();
    List<Consulta> findTop200ByUsuarioOrderByCreadoEnDesc(Usuario usuario);
}
