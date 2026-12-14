package com.textil.asistente.repository;

import com.textil.asistente.model.Burbuja;
import com.textil.asistente.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BurbujaRepository extends JpaRepository<Burbuja, Long> {
    List<Burbuja> findByAutorOrderByIdAsc(Usuario autor);

    /** Burbujas propias y de niveles inferiores de la piramide (nivel numerico mayor). */
    @Query("select b from Burbuja b where b.autor = :u or b.autor.rol.nivel > :nivel")
    List<Burbuja> visiblesPara(Usuario u, Integer nivel);
}
