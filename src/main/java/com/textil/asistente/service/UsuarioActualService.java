package com.textil.asistente.service;

import com.textil.asistente.exception.AccesoDenegadoException;
import com.textil.asistente.model.Rol;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Usuario dueno del token y control de acceso por nivel de la piramide (RNF02). */
@Service
@RequiredArgsConstructor
public class UsuarioActualService {

    /** Supervisor y niveles superiores. */
    public static final int NIVEL_SUPERVISOR = 3;
    /** Planeamiento y Gerencia. */
    public static final int NIVEL_PLANEAMIENTO = 2;

    private final UsuarioRepository usuarioRepository;

    public Usuario obtener() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) throw new AccesoDenegadoException("No hay una sesion activa");
        return usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccesoDenegadoException("Usuario de la sesion no encontrado"));
    }

    /** Un nivel menor es mas alto en la piramide. */
    public static boolean tieneNivel(Usuario u, int nivelMaximo) {
        return u.getRol().getNivel() <= nivelMaximo;
    }

    public Usuario exigirNivel(int nivelMaximo) {
        Usuario u = obtener();
        if (!tieneNivel(u, nivelMaximo)) {
            throw new AccesoDenegadoException("Tu perfil (" + u.getRol().getNombre() + ") no tiene acceso a esta informacion");
        }
        return u;
    }

    public static boolean veDatosComerciales(Usuario u) {
        return !Rol.OPERARIO.equals(u.getRol().getCodigo());
    }
}
