package com.systempos.config;

import com.systempos.model.Producto;
import com.systempos.model.Usuario;
import com.systempos.repository.ProductoRepository;
import com.systempos.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Carga un usuario y productos de ejemplo cuando se ejecuta con el perfil "demo".
 * Útil para pruebas manuales y para la demostración en el video.
 * Usuario: demo / demo123 (rol ADMIN).
 */
@Component
@Profile("demo")
public class DatosDemo implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final PasswordEncoder passwordEncoder;

    public DatosDemo(UsuarioRepository usuarioRepository, ProductoRepository productoRepository,
                     PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.findByUsuario("demo").isEmpty()) {
            Usuario demo = new Usuario();
            demo.setNombre("Usuario de demostración");
            demo.setEmail("demo@almastock.local");
            demo.setUsuario("demo");
            demo.setClave(passwordEncoder.encode("demo123"));
            demo.setRol("admin");
            demo.setEstado(1);
            usuarioRepository.save(demo);
        }
        if (productoRepository.count() == 0) {
            crear("7701001", "Arroz Diana 500 g", "2100", "2800", 40, 10);
            crear("7701002", "Aceite Premier 1 L", "9800", "12500", 6, 8);
            crear("7701003", "Azúcar Manuelita 1 kg", "3900", "4900", 0, 5);
            crear("7701004", "Leche Alpina 1 L", "3600", "4500", 24, 12);
            crear("7701005", "Café Sello Rojo 250 g", "7200", "9500", 15, 5);
        }
    }

    private void crear(String codigo, String nombre, String compra, String venta, int stock, int minimo) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setPrecioCompra(new BigDecimal(compra));
        p.setPrecioVenta(new BigDecimal(venta));
        p.setStock(stock);
        p.setStockMinimo(minimo);
        p.setActivo(1);
        productoRepository.save(p);
    }
}
