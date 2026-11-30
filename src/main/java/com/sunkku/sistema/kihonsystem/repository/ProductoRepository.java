
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Producto;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

        // Validar códigos duplicados
        boolean existsByCodigoIgnoreCase(String codigo);

        boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

        // Buscar producto por código
        Optional<Producto> findByCodigoIgnoreCase(String codigo);

        // Buscar productos por nombre
        List<Producto> findByNombreContainingIgnoreCase(String nombre);

        // Buscar y bloquear un producto durante una operación de inventario.
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT p FROM Producto p WHERE p.id = :id")
        Optional<Producto> buscarPorIdConBloqueo(@Param("id") Long id);

        // Filtrar productos por categoría
        List<Producto> findByCategoriaId(Long categoriaId);

        // Filtrar productos por estado
        List<Producto> findByEstadoIgnoreCase(String estado);

        // Buscar productos disponibles para la venta
        List<Producto> findByEstadoIgnoreCaseAndStockActualGreaterThan(
                        String estado,
                        Integer stock);

        // Obtener productos con stock bajo
        @Query("""
                            SELECT p
                            FROM Producto p
                            WHERE p.stockActual <= p.stockMinimo
                        """)
        List<Producto> findProductosConStockBajo();

        // Contar productos por categoría
        @Query("""
                            SELECT p.categoria.id, COUNT(p)
                            FROM Producto p
                            GROUP BY p.categoria.id
                        """)
        List<Object[]> contarProductosPorCategoria();

        // Buscar productos por categoría y estado
        List<Producto> findByCategoriaIdAndEstadoIgnoreCase(
                        Long categoriaId,
                        String estado);

        // Buscar productos por nombre o código
        @Query("""
                            SELECT p
                            FROM Producto p
                            WHERE LOWER(p.nombre) LIKE LOWER(CONCAT('%', :termino, '%'))
                               OR LOWER(p.codigo) LIKE LOWER(CONCAT('%', :termino, '%'))
                        """)
        List<Producto> buscarPorNombreOCodigo(
                        @Param("termino") String termino);
}
