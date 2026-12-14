package com.textil.asistente.repository;

import com.textil.asistente.model.Burbuja;
import com.textil.asistente.model.BurbujaConexion;
import com.textil.asistente.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BurbujaConexionRepository extends JpaRepository<BurbujaConexion, Long> {
    List<BurbujaConexion> findByOrigenAutor(Usuario autor);
    boolean existsByOrigenAndDestino(Burbuja origen, Burbuja destino);

    @Modifying
    @Query("delete from BurbujaConexion c where c.origen = :b or c.destino = :b")
    void eliminarDe(Burbuja b);
}
