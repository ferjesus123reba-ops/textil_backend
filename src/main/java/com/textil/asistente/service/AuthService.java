package com.textil.asistente.service;

import com.textil.asistente.dto.*;
import com.textil.asistente.exception.ReglaNegocioException;
import com.textil.asistente.mapper.Mapper;
import com.textil.asistente.model.Rol;
import com.textil.asistente.model.Usuario;
import com.textil.asistente.repository.RolRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import com.textil.asistente.repository.UsuarioRepository;
import com.textil.asistente.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;

    @org.springframework.beans.factory.annotation.Value("${app.datos.ejemplo:false}")
    private boolean datosEjemplo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginIntentosService loginIntentos;
    private final UsuarioActualService usuarioActual;
    private final RolRepository rolRepository;

    public LoginRespuestaDTO login(LoginDTO dto) {
        String ingresado = dto.username().trim();
        Optional<Usuario> opt = usuarioRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(ingresado, ingresado);
        String clave = opt.map(Usuario::getUsername).orElse(ingresado);

        long espera = loginIntentos.minutosBloqueado(clave);
        if (espera > 0) {
            throw new ReglaNegocioException("Demasiados intentos fallidos. Espera " + espera + " minutos.");
        }
        if (opt.isEmpty() || !passwordEncoder.matches(dto.password(), opt.get().getPassword())) {
            loginIntentos.registrarFallo(clave);
            throw new ReglaNegocioException("Usuario o contrasena incorrectos");
        }
        Usuario u = opt.get();
        if (!Boolean.TRUE.equals(u.getActivo())) throw new ReglaNegocioException("Tu cuenta esta desactivada");
        loginIntentos.registrarExito(clave);
        return new LoginRespuestaDTO(jwtUtil.generarToken(u.getUsername(), u.getRol().getCodigo()), Mapper.usuario(u));
    }

    public UsuarioDTO perfil() {
        return Mapper.usuario(usuarioActual.obtener());
    }

    /** Lista para la pantalla de ingreso de la demo (datos simulados, sin contrasenas). */
    /** Perfiles de un clic en el login: solo cuando estan activos los datos de ejemplo (para no exponer usuarios reales). */
    public List<UsuarioDemoDTO> usuariosDemo() {
        if (!datosEjemplo) return List.of();
        return usuarioRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .sorted(Comparator.comparing((Usuario u) -> u.getRol().getNivel()).reversed())
                .map(u -> new UsuarioDemoDTO(u.getUsername(), u.getNombreCompleto(), u.getArea(),
                        u.getRol().getNombre(), u.getRol().getNivel()))
                .toList();
    }

    public List<RolDTO> roles() {
        return rolRepository.findAllByOrderByNivelAsc().stream().map(Mapper::rol).toList();
    }

    /**
     * Registro en 3 etapas. El usuario ELIGE un rol existente (no lo crea).
     * Roles de nivel 1 y 2 (Gerencia, Planeamiento) quedan inactivos hasta que Gerencia los apruebe.
     */
    @Transactional
    public RegistroRespuestaDTO registrar(RegistroDTO dto) {
        if (!dto.password().equals(dto.confirmar())) throw new ReglaNegocioException("Las contrasenas no coinciden");
        String email = dto.email().trim().toLowerCase(Locale.ROOT);
        String apodo = dto.apodo().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmailIgnoreCase(email)) throw new ReglaNegocioException("Ese correo ya esta registrado");
        if (usuarioRepository.existsByApodoIgnoreCase(apodo)) throw new ReglaNegocioException("Ese apodo ya esta en uso, elige otro");
        Rol rol = rolRepository.findById(dto.rolId()).orElseThrow(() -> new ReglaNegocioException("El rol elegido no existe"));

        String base = email.substring(0, email.indexOf('@')).replaceAll("[^a-z0-9]", "");
        if (base.length() < 3) base = apodo.replaceAll("[^a-z0-9]", "");
        String username = base;
        for (int i = 2; usuarioRepository.existsByUsernameIgnoreCase(username); i++) username = base + i;

        boolean requiereAprobacion = rol.getNivel() <= 2;
        String area = dto.area() == null || dto.area().isBlank() ? rol.getNombre() : dto.area().trim();
        usuarioRepository.save(Usuario.builder().username(username).nombres(dto.nombres().trim())
                .apellidos(dto.apellidos().trim()).apodo(apodo).email(email).celular(dto.celular())
                .area(area).rol(rol).password(passwordEncoder.encode(dto.password()))
                .activo(!requiereAprobacion).build());
        return new RegistroRespuestaDTO(username, requiereAprobacion, requiereAprobacion
                ? "Cuenta creada. Por ser un rol de nivel " + rol.getNivel() + ", Gerencia debe aprobarla antes de ingresar."
                : "Cuenta creada. Ya puedes ingresar con tu correo o con el usuario " + username + ".");
    }
}
