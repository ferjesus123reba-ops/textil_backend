package com.textil.asistente.repository;

import com.textil.asistente.model.Mensaje;
import com.textil.asistente.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {
    /** Hilos donde el usuario es autor o fue mencionado. */
    @Query("select distinct m from Mensaje m left join m.mencionados u where m.hilo is null and (m.autor = :u or u = :u) order by m.creadoEn desc")
    List<Mensaje> hilosDe(Usuario u);

    List<Mensaje> findByHiloOrderByCreadoEnAsc(Mensaje hilo);
}
