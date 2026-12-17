package com.systempos.repository;

import com.systempos.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    Optional<Producto> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    List<Producto> findByActivo(Integer activo);

    List<Producto> findByStockAndActivo(Integer stock, Integer activo);

    @Query("SELECT p FROM Producto p WHERE p.activo = 1 AND p.stock <= p.stockMinimo ORDER BY p.stock")
    List<Producto> findConStockBajo();

    long countByProveedorId(Long proveedorId);

    List<Producto> findByNombreContainingIgnoreCaseOrCodigoContainingIgnoreCase(String nombre, String codigo);
}
