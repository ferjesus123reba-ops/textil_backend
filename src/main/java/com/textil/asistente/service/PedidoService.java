package com.textil.asistente.service;

import com.textil.asistente.dto.PedidoDTO;
import com.textil.asistente.exception.ReglaNegocioException;
import com.textil.asistente.exception.ResourceNotFoundException;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.model.Pedido;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** RF02: ubicacion y avance de un pedido. Oculta datos comerciales al Operario (RNF02). */
@Service
@RequiredArgsConstructor
public class PedidoService {

    private final PedidoRepository pedidoRepository;

    public static String validarCodigo(String codigo) {
        String c = codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
        if (!c.matches(Pedido.PATRON_CODIGO)) {
            throw new ReglaNegocioException("Codigo de pedido invalido. Usa el formato PED-2026-0001");
        }
        return c;
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> buscar(String codigo) {
        return pedidoRepository.findById(validarCodigo(codigo));
    }

    @Transactional(readOnly = true)
    public PedidoDTO obtener(String codigo, Usuario usuario) {
        Pedido p = buscar(codigo).orElseThrow(() ->
                new ResourceNotFoundException("No existe el pedido " + codigo.trim().toUpperCase(Locale.ROOT)));
        return Mapper.pedido(p, UsuarioActualService.veDatosComerciales(usuario));
    }

    @Transactional(readOnly = true)
    public List<PedidoDTO> listar(Usuario usuario) {
        boolean comercial = UsuarioActualService.veDatosComerciales(usuario);
        return pedidoRepository.findAllByOrderByFechaEntregaAsc().stream().map(p -> Mapper.pedido(p, comercial)).toList();
    }
}
