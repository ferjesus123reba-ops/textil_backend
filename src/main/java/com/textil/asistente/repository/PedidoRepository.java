package com.textil.asistente.repository;

import com.textil.asistente.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, String> {
    List<Pedido> findAllByOrderByFechaEntregaAsc();
}
