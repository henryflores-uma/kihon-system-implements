
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.Categoria;
import com.sunkku.sistema.kihonsystem.model.Producto;
import com.sunkku.sistema.kihonsystem.model.Promocion;
import com.sunkku.sistema.kihonsystem.model.Servicio;
import com.sunkku.sistema.kihonsystem.repository.PromocionRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PromocionService {

    private static final String ACTIVO = "ACTIVO";
    private static final String INACTIVO = "INACTIVO";

    private static final String GENERAL = "GENERAL";
    private static final String PRODUCTO = "PRODUCTO";
    private static final String SERVICIO = "SERVICIO";
    private static final String CATEGORIA = "CATEGORIA";

    private static final String PORCENTAJE = "PORCENTAJE";
    private static final String MONTO_FIJO = "MONTO_FIJO";

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal CERO = BigDecimal.ZERO;

    private final PromocionRepository promocionRepository;

    public PromocionService(PromocionRepository promocionRepository) {
        this.promocionRepository = promocionRepository;
    }

    // =========================================================
    // LISTAR TODAS LAS PROMOCIONES
    // =========================================================

    @Transactional(readOnly = true)
    public List<Promocion> listarTodas() {
        return promocionRepository.findAll();
    }

    // =========================================================
    // BUSCAR POR ID
    // =========================================================

    @Transactional(readOnly = true)
    public Promocion buscarPorId(Long id) {

        validarId(id);

        return promocionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La promoción indicada no existe"));
    }

    // =========================================================
    // LISTAR POR ESTADO
    // =========================================================

    @Transactional(readOnly = true)
    public List<Promocion> listarPorEstado(String estado) {

        validarEstado(estado);

        return promocionRepository
                .findByEstadoOrderByFechaCreacionDesc(
                        normalizar(estado));
    }

    // =========================================================
    // LISTAR PROMOCIONES VIGENTES
    // =========================================================

    @Transactional(readOnly = true)
    public List<Promocion> listarVigentes() {

        LocalDateTime ahora = LocalDateTime.now();

        return promocionRepository
                .findByEstadoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                        ACTIVO,
                        ahora,
                        ahora);
    }

    // =========================================================
    // BUSCAR POR NOMBRE
    // =========================================================

    @Transactional(readOnly = true)
    public List<Promocion> buscarPorNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "Debes indicar el nombre de la promoción");
        }

        return promocionRepository
                .findByNombreContainingIgnoreCase(nombre.trim());
    }

    // =========================================================
    // BUSCAR POR TIPO DE DESCUENTO
    // =========================================================

    @Transactional(readOnly = true)
    public List<Promocion> buscarPorTipoDescuento(String tipo) {

        if (tipo == null || tipo.isBlank()) {
            throw new IllegalArgumentException(
                    "Debes indicar el tipo de descuento");
        }

        String tipoNormalizado = normalizar(tipo);

        if (!PORCENTAJE.equals(tipoNormalizado)
                && !MONTO_FIJO.equals(tipoNormalizado)) {

            throw new IllegalArgumentException(
                    "El tipo de descuento no es válido");
        }

        return promocionRepository.findByTipoDescuento(tipoNormalizado);
    }

    // =========================================================
    // BUSCAR POR USUARIO CREADOR
    // =========================================================

    @Transactional(readOnly = true)
    public List<Promocion> buscarPorUsuario(Long usuarioId) {

        validarId(usuarioId);

        return promocionRepository.findByUsuarioCreacionId(usuarioId);
    }

    // =========================================================
    // GUARDAR PROMOCIÓN
    // =========================================================

    @Transactional
    public Promocion guardar(Promocion promocion) {

        if (promocion == null) {
            throw new IllegalArgumentException(
                    "La promoción no puede ser nula");
        }

        if (promocion.getId() != null) {

            validarId(promocion.getId());

            if (!promocionRepository.existsById(promocion.getId())) {
                throw new IllegalArgumentException(
                        "La promoción que intentas editar no existe");
            }
        }

        normalizarDatos(promocion);

        validarPromocion(promocion);

        boolean nombreDuplicado = promocionRepository.existsByNombreIgnoreCase(
                promocion.getNombre());

        if (nombreDuplicado) {

            boolean mismoRegistro = promocion.getId() != null
                    && promocionRepository.findById(promocion.getId())
                            .map(existente -> existente.getNombre()
                                    .equalsIgnoreCase(promocion.getNombre()))
                            .orElse(false);

            if (!mismoRegistro) {
                throw new IllegalArgumentException(
                        "Ya existe una promoción con ese nombre");
            }
        }

        return promocionRepository.save(promocion);
    }

    // =========================================================
    // NORMALIZAR DATOS
    // =========================================================

    private void normalizarDatos(Promocion promocion) {

        promocion.setNombre(promocion.getNombre() == null
                ? null
                : promocion.getNombre().trim());

        promocion.setAlcance(normalizarNullable(
                promocion.getAlcance()));

        promocion.setTipoDescuento(normalizarNullable(
                promocion.getTipoDescuento()));

        promocion.setEstado(normalizarNullable(
                promocion.getEstado()));
    }

    private String normalizarNullable(String valor) {

        if (valor == null) {
            return null;
        }

        return normalizar(valor);
    }

    private String normalizar(String valor) {

        return valor.trim().toUpperCase(Locale.ROOT);
    }

    // =========================================================
    // DESACTIVAR PROMOCIÓN
    // =========================================================

    @Transactional
    public Promocion desactivar(Long id) {

        Promocion promocion = buscarPorId(id);

        promocion.setEstado(INACTIVO);

        return promocionRepository.save(promocion);
    }

    // =========================================================
    // ACTIVAR PROMOCIÓN
    // =========================================================

    @Transactional
    public Promocion activar(Long id) {

        Promocion promocion = buscarPorId(id);

        validarPromocion(promocion);

        promocion.setEstado(ACTIVO);

        return promocionRepository.save(promocion);
    }

    // =========================================================
    // EVALUAR PROMOCIÓN PARA PRODUCTO
    // =========================================================

    @Transactional(readOnly = true)
    public ResultadoPromocion evaluarProducto(
            Producto producto,
            BigDecimal precio) {

        if (producto == null) {
            throw new IllegalArgumentException(
                    "El producto es obligatorio");
        }

        return evaluarMejorPromocion(producto, null, precio);
    }

    // =========================================================
    // EVALUAR PROMOCIÓN PARA SERVICIO
    // =========================================================

    @Transactional(readOnly = true)
    public ResultadoPromocion evaluarServicio(
            Servicio servicio,
            BigDecimal precio) {

        if (servicio == null) {
            throw new IllegalArgumentException(
                    "El servicio es obligatorio");
        }

        return evaluarMejorPromocion(null, servicio, precio);
    }

    // =========================================================
    // CALCULAR LA MEJOR PROMOCIÓN
    // =========================================================

    private ResultadoPromocion evaluarMejorPromocion(
            Producto producto,
            Servicio servicio,
            BigDecimal precio) {

        validarPrecio(precio);

        LocalDateTime ahora = LocalDateTime.now();

        List<Promocion> promociones = promocionRepository
                .findByEstadoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
                        ACTIVO,
                        ahora,
                        ahora);

        return promociones.stream()
                .filter(promocion -> aplicaPromocion(promocion, producto, servicio))
                .map(promocion -> crearResultado(promocion, precio))
                .max((a, b) -> {

                    int comparacionDescuento = a.descuento().compareTo(b.descuento());

                    if (comparacionDescuento != 0) {
                        return comparacionDescuento;
                    }

                    Long idA = a.promocionId();
                    Long idB = b.promocionId();

                    if (idA == null) {
                        return idB == null ? 0 : -1;
                    }

                    if (idB == null) {
                        return 1;
                    }

                    return idA.compareTo(idB);
                })
                .orElseGet(ResultadoPromocion::sinPromocion);
    }

    // =========================================================
    // VERIFICAR SI LA PROMOCIÓN APLICA
    // =========================================================

    private boolean aplicaPromocion(
            Promocion promocion,
            Producto producto,
            Servicio servicio) {

        if (promocion == null || promocion.getAlcance() == null) {
            return false;
        }

        String alcance = normalizar(promocion.getAlcance());

        if (GENERAL.equals(alcance)) {
            return true;
        }

        if (PRODUCTO.equals(alcance)) {

            return producto != null
                    && contieneId(
                            promocion.getProductos(),
                            producto.getId());
        }

        if (SERVICIO.equals(alcance)) {

            return servicio != null
                    && contieneId(
                            promocion.getServicios(),
                            servicio.getId());
        }

        if (CATEGORIA.equals(alcance)) {

            Categoria categoria = producto != null
                    ? producto.getCategoria()
                    : servicio != null
                            ? servicio.getCategoria()
                            : null;

            return categoria != null
                    && contieneId(
                            promocion.getCategorias(),
                            categoria.getId());
        }

        return false;
    }

    // =========================================================
    // COMPARAR IDENTIFICADORES
    // =========================================================

    private <T> boolean contieneId(Set<T> elementos, Long id) {

        if (elementos == null || elementos.isEmpty() || id == null) {
            return false;
        }

        return elementos.stream().anyMatch(elemento -> {

            if (elemento instanceof Producto p) {
                return id.equals(p.getId());
            }

            if (elemento instanceof Servicio s) {
                return id.equals(s.getId());
            }

            if (elemento instanceof Categoria c) {
                return id.equals(c.getId());
            }

            return false;
        });
    }

    // =========================================================
    // CALCULAR DESCUENTO
    // =========================================================

    private ResultadoPromocion crearResultado(
            Promocion promocion,
            BigDecimal precio) {

        BigDecimal valor = promocion.getValorDescuento();

        if (valor == null || valor.compareTo(CERO) <= 0) {
            throw new IllegalStateException(
                    "La promoción contiene un descuento inválido");
        }

        String tipo = normalizar(promocion.getTipoDescuento());

        BigDecimal descuento;

        if (PORCENTAJE.equals(tipo)) {

            descuento = precio
                    .multiply(valor)
                    .divide(CIEN, 2, RoundingMode.HALF_UP);

        } else if (MONTO_FIJO.equals(tipo)) {

            descuento = valor.setScale(
                    2,
                    RoundingMode.HALF_UP);

        } else {

            throw new IllegalStateException(
                    "La promoción contiene un tipo de descuento inválido");
        }

        descuento = descuento.min(precio)
                .setScale(2, RoundingMode.HALF_UP);

        return new ResultadoPromocion(
                promocion.getId(),
                promocion.getNombre(),
                tipo,
                valor,
                descuento);
    }

    // =========================================================
    // VALIDAR PROMOCIÓN
    // =========================================================

    private void validarPromocion(Promocion promocion) {

        if (promocion.getNombre() == null
                || promocion.getNombre().isBlank()) {

            throw new IllegalArgumentException(
                    "El nombre de la promoción es obligatorio");
        }

        if (promocion.getNombre().length() > 150) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar los 150 caracteres");
        }

        if (promocion.getAlcance() == null
                || promocion.getAlcance().isBlank()) {

            throw new IllegalArgumentException(
                    "El alcance de la promoción es obligatorio");
        }

        if (promocion.getTipoDescuento() == null
                || promocion.getTipoDescuento().isBlank()) {

            throw new IllegalArgumentException(
                    "El tipo de descuento es obligatorio");
        }

        if (promocion.getValorDescuento() == null
                || promocion.getValorDescuento().compareTo(CERO) <= 0) {

            throw new IllegalArgumentException(
                    "El valor del descuento debe ser mayor que cero");
        }

        if (promocion.getFechaInicio() == null
                || promocion.getFechaFin() == null) {

            throw new IllegalArgumentException(
                    "Las fechas de vigencia son obligatorias");
        }

        if (!promocion.getFechaFin().isAfter(
                promocion.getFechaInicio())) {

            throw new IllegalArgumentException(
                    "La fecha de fin debe ser posterior a la fecha de inicio");
        }

        if (promocion.getUsuarioCreacion() == null
                || promocion.getUsuarioCreacion().getId() == null) {

            throw new IllegalArgumentException(
                    "Debes indicar el usuario que crea la promoción");
        }

        String alcance = promocion.getAlcance();
        String tipo = promocion.getTipoDescuento();
        String estado = promocion.getEstado();

        if (!GENERAL.equals(alcance)
                && !PRODUCTO.equals(alcance)
                && !SERVICIO.equals(alcance)
                && !CATEGORIA.equals(alcance)) {

            throw new IllegalArgumentException(
                    "El alcance de la promoción no es válido");
        }

        if (!PORCENTAJE.equals(tipo)
                && !MONTO_FIJO.equals(tipo)) {

            throw new IllegalArgumentException(
                    "El tipo de descuento no es válido");
        }

        if (PORCENTAJE.equals(tipo)
                && promocion.getValorDescuento().compareTo(CIEN) > 0) {

            throw new IllegalArgumentException(
                    "El descuento porcentual no puede superar el 100%");
        }

        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException(
                    "El estado de la promoción es obligatorio");
        }

        if (!ACTIVO.equals(estado) && !INACTIVO.equals(estado)) {
            throw new IllegalArgumentException(
                    "El estado de la promoción no es válido");
        }

        validarRelacionesPorAlcance(promocion, alcance);
    }

    // =========================================================
    // VALIDAR RELACIONES SEGÚN EL ALCANCE
    // =========================================================

    private void validarRelacionesPorAlcance(
            Promocion promocion,
            String alcance) {

        Set<Producto> productos = promocion.getProductos();
        Set<Servicio> servicios = promocion.getServicios();
        Set<Categoria> categorias = promocion.getCategorias();

        boolean tieneProductos = productos != null && !productos.isEmpty();

        boolean tieneServicios = servicios != null && !servicios.isEmpty();

        boolean tieneCategorias = categorias != null && !categorias.isEmpty();

        switch (alcance) {

            case GENERAL -> {

                if (tieneProductos || tieneServicios || tieneCategorias) {
                    throw new IllegalArgumentException(
                            "Una promoción GENERAL no debe tener "
                                    + "artículos ni categorías asociados");
                }
            }

            case PRODUCTO -> {

                if (!tieneProductos) {
                    throw new IllegalArgumentException(
                            "Debes seleccionar al menos un producto");
                }

                if (tieneServicios || tieneCategorias) {
                    throw new IllegalArgumentException(
                            "Una promoción PRODUCTO solo puede tener "
                                    + "productos asociados");
                }
            }

            case SERVICIO -> {

                if (!tieneServicios) {
                    throw new IllegalArgumentException(
                            "Debes seleccionar al menos un servicio");
                }

                if (tieneProductos || tieneCategorias) {
                    throw new IllegalArgumentException(
                            "Una promoción SERVICIO solo puede tener "
                                    + "servicios asociados");
                }
            }

            case CATEGORIA -> {

                if (!tieneCategorias) {
                    throw new IllegalArgumentException(
                            "Debes seleccionar al menos una categoría");
                }

                if (tieneProductos || tieneServicios) {
                    throw new IllegalArgumentException(
                            "Una promoción CATEGORIA solo puede tener "
                                    + "categorías asociadas");
                }
            }

            default -> throw new IllegalArgumentException(
                    "El alcance de la promoción no es válido");
        }
    }

    // =========================================================
    // VALIDAR PRECIO
    // =========================================================

    private void validarPrecio(BigDecimal precio) {

        if (precio == null || precio.compareTo(CERO) < 0) {
            throw new IllegalArgumentException(
                    "El precio debe ser mayor o igual a cero");
        }
    }

    // =========================================================
    // VALIDAR ESTADO
    // =========================================================

    private void validarEstado(String estado) {

        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException(
                    "Debes indicar el estado");
        }

        String normalizado = normalizar(estado);

        if (!ACTIVO.equals(normalizado)
                && !INACTIVO.equals(normalizado)) {

            throw new IllegalArgumentException(
                    "El estado indicado no es válido");
        }
    }

    // =========================================================
    // VALIDAR IDENTIFICADOR
    // =========================================================

    private void validarId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El identificador indicado no es válido");
        }
    }

    // =========================================================
    // RESULTADO DE LA PROMOCIÓN
    // =========================================================

    public record ResultadoPromocion(
            Long promocionId,
            String nombre,
            String tipoDescuento,
            BigDecimal valorDescuento,
            BigDecimal descuento) {

        public static ResultadoPromocion sinPromocion() {

            return new ResultadoPromocion(
                    null,
                    null,
                    null,
                    null,
                    BigDecimal.ZERO.setScale(2));
        }
    }
}
