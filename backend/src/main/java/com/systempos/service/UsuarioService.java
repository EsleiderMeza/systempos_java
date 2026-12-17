package com.systempos.service;

import com.systempos.exception.DatoInvalidoException;
import com.systempos.exception.RecursoNoEncontradoException;
import com.systempos.model.Usuario;
import com.systempos.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * Gestión de usuarios. La contraseña solo se cifra cuando se recibe en texto plano
 * (al crear o al cambiarla), nunca al editar otros datos.
 */
@Service
public class UsuarioService {

    public static final Set<String> ROLES = Set.of("admin", "operador");
    private static final int LONGITUD_MINIMA_CLAVE = 6;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    public Usuario obtener(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario", id));
    }

    public Usuario crear(Usuario datos, String clave) {
        if (usuarioRepository.findByUsuario(datos.getUsuario()).isPresent()) {
            throw new DatoInvalidoException("El nombre de usuario ya existe");
        }
        validarRol(datos.getRol());
        Usuario nuevo = new Usuario();
        copiarDatos(datos, nuevo);
        nuevo.setClave(cifrar(clave));
        nuevo.setEstado(1);
        return usuarioRepository.save(nuevo);
    }

    public Usuario actualizar(Long id, Usuario datos, String nuevaClave) {
        validarRol(datos.getRol());
        Usuario existente = obtener(id);
        usuarioRepository.findByUsuario(datos.getUsuario())
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new DatoInvalidoException("El nombre de usuario ya existe");
                });
        copiarDatos(datos, existente);
        if (nuevaClave != null && !nuevaClave.isBlank()) {
            existente.setClave(cifrar(nuevaClave));
        }
        return usuarioRepository.save(existente);
    }

    public Usuario cambiarEstado(Long id, boolean activo, String usuarioActual) {
        Usuario usuario = obtener(id);
        if (!activo && usuario.getUsuario().equals(usuarioActual)) {
            throw new DatoInvalidoException("No puede desactivar su propio usuario");
        }
        usuario.setEstado(activo ? 1 : 0);
        return usuarioRepository.save(usuario);
    }

    private String cifrar(String clave) {
        if (clave == null || clave.length() < LONGITUD_MINIMA_CLAVE) {
            throw new DatoInvalidoException("La contraseña debe tener al menos " + LONGITUD_MINIMA_CLAVE + " caracteres");
        }
        return passwordEncoder.encode(clave);
    }

    private static void validarRol(String rol) {
        if (rol == null || !ROLES.contains(rol.toLowerCase())) {
            throw new DatoInvalidoException("Rol no válido: " + rol);
        }
    }

    private static void copiarDatos(Usuario origen, Usuario destino) {
        if (origen.getUsuario() == null || origen.getUsuario().isBlank()
                || origen.getNombre() == null || origen.getNombre().isBlank()) {
            throw new DatoInvalidoException("Nombre y usuario son obligatorios");
        }
        destino.setNombre(origen.getNombre().trim());
        destino.setEmail(origen.getEmail());
        destino.setUsuario(origen.getUsuario().trim());
        destino.setRol(origen.getRol().toLowerCase());
    }
}
