package com.systempos.api;

import com.systempos.model.Usuario;
import com.systempos.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Inicio de sesión simple para clientes externos. Las apps de escritorio y móvil
 * usan HTTP Basic sobre /api/v1; este endpoint solo confirma usuario, clave y rol.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class RestApiController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public RestApiController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credenciales) {
        String usuario = credenciales.get("usuario");
        String clave = credenciales.get("clave");
        if (usuario == null || clave == null) {
            return respuesta(HttpStatus.BAD_REQUEST, Map.of("success", false, "mensaje", "Usuario y clave son obligatorios"));
        }
        return usuarioRepository.findByUsuario(usuario)
                .filter(this::estaActivo)
                .filter(u -> passwordEncoder.matches(clave, u.getClave()))
                .map(u -> respuesta(HttpStatus.OK, Map.of(
                        "success", true,
                        "mensaje", "Login exitoso",
                        "usuario", u.getUsuario(),
                        "rol", java.util.Objects.toString(u.getRol(), ""))))
                .orElseGet(() -> respuesta(HttpStatus.UNAUTHORIZED,
                        Map.of("success", false, "mensaje", "Usuario o contraseña incorrectos")));
    }

    private boolean estaActivo(Usuario usuario) {
        return usuario.getEstado() != null && usuario.getEstado() != 0;
    }

    private static ResponseEntity<Map<String, Object>> respuesta(HttpStatus estado, Map<String, Object> cuerpo) {
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
