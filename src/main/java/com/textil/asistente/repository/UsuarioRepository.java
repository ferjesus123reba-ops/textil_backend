package com.textil.asistente.repository;

import com.textil.asistente.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsername(String username);
    Optional<Usuario> findByUsernameIgnoreCaseOrEmailIgnoreCase(String username, String email);
    Optional<Usuario> findByApodoIgnoreCase(String apodo);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByApodoIgnoreCase(String apodo);
    List<Usuario> findAllByOrderByIdAsc();
}
