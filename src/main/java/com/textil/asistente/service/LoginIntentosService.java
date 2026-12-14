package com.textil.asistente.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/** Bloqueo temporal tras 5 intentos fallidos (reutilizado de sis-lab). */
@Service
public class LoginIntentosService {

    private static final int MAX_INTENTOS = 5;
    private static final Duration BLOQUEO = Duration.ofMinutes(5);

    /** Los fallos sueltos se olvidan tras este tiempo sin nuevos intentos. */
    private static final Duration OLVIDO = Duration.ofMinutes(15);
    private static final int MAX_REGISTROS = 5000;

    private record Registro(int fallos, Instant bloqueadoHasta, Instant ultimoFallo) {}

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    private String clave(String usuario) {
        return usuario == null ? "" : usuario.trim().toLowerCase();
    }

    /** Minutos que faltan de bloqueo, o 0 si puede intentar. */
    public long minutosBloqueado(String usuario) {
        Registro r = registros.get(clave(usuario));
        if (r == null || r.bloqueadoHasta() == null) return 0;
        long seg = Duration.between(Instant.now(), r.bloqueadoHasta()).getSeconds();
        if (seg <= 0) {
            registros.remove(clave(usuario));
            return 0;
        }
        return Math.max(1, (seg + 59) / 60);
    }

    public void registrarFallo(String usuario) {
        Instant ahora = Instant.now();
        if (registros.size() > MAX_REGISTROS) { // evita que intentos con nombres inventados llenen la memoria
            registros.entrySet().removeIf(e -> caducado(e.getValue(), ahora));
        }
        registros.compute(clave(usuario), (k, r) -> {
            int previos = (r == null || caducado(r, ahora)) ? 0 : r.fallos();
            int fallos = previos + 1;
            Instant hasta = fallos >= MAX_INTENTOS ? ahora.plus(BLOQUEO) : null;
            return new Registro(hasta != null ? 0 : fallos, hasta, ahora);
        });
    }

    private static boolean caducado(Registro r, Instant ahora) {
        boolean bloqueoVigente = r.bloqueadoHasta() != null && r.bloqueadoHasta().isAfter(ahora);
        return !bloqueoVigente && r.ultimoFallo().isBefore(ahora.minus(OLVIDO));
    }

    public void registrarExito(String usuario) {
        registros.remove(clave(usuario));
    }
}
