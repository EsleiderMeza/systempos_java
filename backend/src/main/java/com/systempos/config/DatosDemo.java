package com.systempos.config;

import com.systempos.dto.MovimientoRequest;
import com.systempos.model.MotivoMovimiento;
import com.systempos.model.Producto;
import com.systempos.model.Proveedor;
import com.systempos.model.TipoMovimiento;
import com.systempos.model.Usuario;
import com.systempos.repository.ProductoRepository;
import com.systempos.repository.ProveedorRepository;
import com.systempos.repository.UsuarioRepository;
import com.systempos.service.InventarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Carga datos de ejemplo cuando se ejecuta con el perfil "demo":
 * usuario demo / demo123 (ADMIN), proveedores, productos y algunos movimientos.
 */
@Component
@Profile("demo")
public class DatosDemo implements CommandLineRunner {

    private static final String USUARIO_DEMO = "demo";

    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final ProveedorRepository proveedorRepository;
    private final InventarioService inventarioService;
    private final PasswordEncoder passwordEncoder;

    public DatosDemo(UsuarioRepository usuarioRepository, ProductoRepository productoRepository,
                     ProveedorRepository proveedorRepository, InventarioService inventarioService,
                     PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.proveedorRepository = proveedorRepository;
        this.inventarioService = inventarioService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.findByUsuario(USUARIO_DEMO).isEmpty()) {
            Usuario demo = new Usuario();
            demo.setNombre("Usuario de demostración");
            demo.setEmail("demo@almastock.local");
            demo.setUsuario(USUARIO_DEMO);
            demo.setClave(passwordEncoder.encode("demo123"));
            demo.setRol("admin");
            demo.setEstado(1);
            usuarioRepository.save(demo);
        }
        if (productoRepository.count() > 0) {
            return;
        }
        Proveedor granos = proveedor("Distribuidora Granos del Valle", "900123456-1", "6024445566");
        Proveedor lacteos = proveedor("Lácteos La Pradera", "900654321-7", "6017778899");

        Producto arroz = producto("7701001", "Arroz 500 g", "2100", "2800", 10, granos);
        Producto aceite = producto("7701002", "Aceite vegetal 1 L", "9800", "12500", 8, granos);
        Producto azucar = producto("7701003", "Azúcar 1 kg", "3900", "4900", 5, granos);
        Producto leche = producto("7701004", "Leche entera 1 L", "3600", "4500", 12, lacteos);
        Producto cafe = producto("7701005", "Café molido 250 g", "7200", "9500", 5, null);

        mover(arroz, TipoMovimiento.ENTRADA, 50, MotivoMovimiento.COMPRA, "FAC-1001");
        mover(aceite, TipoMovimiento.ENTRADA, 12, MotivoMovimiento.COMPRA, "FAC-1001");
        mover(azucar, TipoMovimiento.ENTRADA, 6, MotivoMovimiento.COMPRA, "FAC-1001");
        mover(leche, TipoMovimiento.ENTRADA, 30, MotivoMovimiento.COMPRA, "FAC-2040");
        mover(cafe, TipoMovimiento.ENTRADA, 15, MotivoMovimiento.COMPRA, "FAC-1002");
        mover(arroz, TipoMovimiento.SALIDA, 10, MotivoMovimiento.VENTA, "REM-001");
        mover(aceite, TipoMovimiento.SALIDA, 6, MotivoMovimiento.VENTA, "REM-002");
        mover(azucar, TipoMovimiento.SALIDA, 6, MotivoMovimiento.VENTA, "REM-002");
        mover(leche, TipoMovimiento.SALIDA, 4, MotivoMovimiento.VENCIMIENTO, "ACTA-07");
        mover(leche, TipoMovimiento.SALIDA, 5, MotivoMovimiento.VENTA, "REM-003");
        mover(cafe, TipoMovimiento.SALIDA, 1, MotivoMovimiento.DANO, null);
    }

    private Proveedor proveedor(String nombre, String documento, String telefono) {
        Proveedor p = new Proveedor();
        p.setNombre(nombre);
        p.setDocumento(documento);
        p.setTelefono(telefono);
        p.setDireccion("Cali, Colombia");
        return proveedorRepository.save(p);
    }

    private Producto producto(String codigo, String nombre, String compra, String venta, int minimo, Proveedor proveedor) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setPrecioCompra(new BigDecimal(compra));
        p.setPrecioVenta(new BigDecimal(venta));
        p.setStock(0);
        p.setStockMinimo(minimo);
        p.setActivo(1);
        p.setProveedor(proveedor);
        return productoRepository.save(p);
    }

    private void mover(Producto producto, TipoMovimiento tipo, int cantidad, MotivoMovimiento motivo, String referencia) {
        inventarioService.registrarMovimiento(
                new MovimientoRequest(producto.getId(), tipo, cantidad, motivo, null, referencia), USUARIO_DEMO);
    }
}
