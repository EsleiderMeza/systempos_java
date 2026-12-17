package com.systempos.service;

import com.systempos.exception.DatoInvalidoException;
import com.systempos.model.Usuario;
import com.systempos.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private UsuarioService servicio;

    @BeforeEach
    void setUp() {
        servicio = new UsuarioService(usuarioRepository, encoder);
        lenient().when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static Usuario usuario(Long id, String login, String rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Persona " + login);
        u.setUsuario(login);
        u.setEmail(login + "@almastock.local");
        u.setRol(rol);
        u.setEstado(1);
        return u;
    }

    @Test
    @DisplayName("Al crear un usuario la contraseña se guarda cifrada")
    void creaConClaveCifrada() {
        Usuario creado = servicio.crear(usuario(null, "ana", "operador"), "secreto1");

        assertThat(creado.getClave()).isNotEqualTo("secreto1");
        assertThat(encoder.matches("secreto1", creado.getClave())).isTrue();
    }

    @Test
    @DisplayName("Editar sin nueva contraseña no vuelve a cifrar el hash (defecto D-05)")
    void editarSinClaveConservaHash() {
        Usuario existente = usuario(3L, "ana", "operador");
        String hash = encoder.encode("secreto1");
        existente.setClave(hash);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(existente));

        Usuario cambios = usuario(3L, "ana", "admin");
        cambios.setClave(hash);
        Usuario guardado = servicio.actualizar(3L, cambios, "");

        assertThat(guardado.getClave()).isEqualTo(hash);
        assertThat(guardado.getRol()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Contraseñas cortas y roles desconocidos se rechazan")
    void validaciones() {
        assertThatThrownBy(() -> servicio.crear(usuario(null, "ana", "operador"), "123"))
                .isInstanceOf(DatoInvalidoException.class);
        assertThatThrownBy(() -> servicio.crear(usuario(null, "ana", "cajero"), "secreto1"))
                .isInstanceOf(DatoInvalidoException.class);
    }

    @Test
    @DisplayName("Un administrador no puede desactivarse a sí mismo")
    void noSeDesactivaASiMismo() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario(1L, "admin", "admin")));

        assertThatThrownBy(() -> servicio.cambiarEstado(1L, false, "admin"))
                .isInstanceOf(DatoInvalidoException.class);
    }
}
