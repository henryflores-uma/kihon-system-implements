package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.dto.PromocionOpcionDTO;
import com.sunkku.sistema.kihonsystem.dto.PromocionRequestDTO;
import com.sunkku.sistema.kihonsystem.dto.PromocionResponseDTO;

import com.sunkku.sistema.kihonsystem.model.Categoria;
import com.sunkku.sistema.kihonsystem.model.Producto;
import com.sunkku.sistema.kihonsystem.model.Promocion;
import com.sunkku.sistema.kihonsystem.model.Servicio;
import com.sunkku.sistema.kihonsystem.model.Usuario;

import com.sunkku.sistema.kihonsystem.repository.CategoriaRepository;
import com.sunkku.sistema.kihonsystem.repository.ProductoRepository;
import com.sunkku.sistema.kihonsystem.repository.PromocionRepository;
import com.sunkku.sistema.kihonsystem.repository.ServicioRepository;
import com.sunkku.sistema.kihonsystem.repository.UsuarioRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
    private final ProductoRepository productoRepository;
    private final ServicioRepository servicioRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public PromocionService(
            PromocionRepository promocionRepository,
            ProductoRepository productoRepository,
            ServicioRepository servicioRepository,
            CategoriaRepository categoriaRepository,
            UsuarioRepository usuarioRepository) {

        this.promocionRepository = promocionRepository;
        this.productoRepository = productoRepository;
        this.servicioRepository = servicioRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // =========================================================
    // LISTAR TODAS LAS PROMOCIONES
    // =========================================================

    @Transactional(readOnly = true)
    public List<Promocion> listarTodas() {

        return promocionRepository.findAllByOrderByFechaCreacionDesc();
    }

    // =========================================================
    // LISTAR PROMOCIONES COMO DTO
    // =========================================================

    @Transactional(readOnly = true)
    public List<PromocionResponseDTO> listarPromocionesDTO() {

        return promocionRepository.findAllByOrderByFechaCreacionDesc()
                .stream()
                .map(this::convertirAResponseDTO)
                .toList();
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
    // BUSCAR POR ID COMO DTO
    // =========================================================

    @Transactional(readOnly = true)
    public PromocionResponseDTO buscarPorIdDTO(Long id) {

        return convertirAResponseDTO(buscarPorId(id));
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
    // GUARDAR PROMOCIÓN MEDIANTE ENTIDAD
    // CONSERVADO PARA COMPATIBILIDAD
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

        validarNombreDuplicado(
                promocion.getNombre(),
                promocion.getId());

        return promocionRepository.save(promocion);
    }

    // =========================================================
    // CREAR O ACTUALIZAR MEDIANTE DTO
    // =========================================================

    @Transactional
    public Promocion guardarDesdeDTO(
            PromocionRequestDTO request,
            String username,
            Long id) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Los datos de la promoción son obligatorios");
        }

        Promocion promocion;
        boolean esNueva = id == null;

        if (esNueva) {

            promocion = new Promocion();

            Usuario usuario = obtenerUsuarioAutenticado(username);

            promocion.setUsuarioCreacion(usuario);

            promocion.setEstado(
                    request.getEstado() == null
                            || request.getEstado().isBlank()
                                    ? ACTIVO
                                    : request.getEstado());

        } else {

            validarId(id);

            promocion = buscarPorId(id);

            if (request.getEstado() != null
                    && !request.getEstado().isBlank()) {

                promocion.setEstado(request.getEstado());
            }
        }

        promocion.setNombre(request.getNombre());
        promocion.setDescripcion(request.getDescripcion());
        promocion.setAlcance(request.getAlcance());
        promocion.setTipoDescuento(request.getTipoDescuento());
        promocion.setValorDescuento(request.getValorDescuento());
        promocion.setFechaInicio(request.getFechaInicio());
        promocion.setFechaFin(request.getFechaFin());

        promocion.setProductos(
                obtenerProductos(request.getProductoIds()));

        promocion.setServicios(
                obtenerServicios(request.getServicioIds()));

        promocion.setCategorias(
                obtenerCategorias(request.getCategoriaIds()));

        normalizarDatos(promocion);

        validarPromocion(promocion);

        validarNombreDuplicado(
                promocion.getNombre(),
                promocion.getId());

        return promocionRepository.save(promocion);
    }

    // =========================================================
    // OBTENER USUARIO AUTENTICADO
    // =========================================================

    private Usuario obtenerUsuarioAutenticado(String username) {

        if (username == null
                || username.isBlank()
                || "anonymousUser".equals(username)) {

            throw new IllegalArgumentException(
                    "No se pudo identificar al usuario autenticado");
        }

        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El usuario autenticado no existe"));
    }

    // =========================================================
    // OBTENER PRODUCTOS POR IDENTIFICADORES
    // =========================================================

    private Set<Producto> obtenerProductos(Set<Long> ids) {

        validarIdentificadores(ids, "producto");

        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }

        List<Producto> encontrados = productoRepository.findAllById(ids);

        if (encontrados.size() != ids.size()) {
            throw new IllegalArgumentException(
                    "Uno o varios productos seleccionados no existen");
        }

        return new HashSet<>(encontrados);
    }

    // =========================================================
    // OBTENER SERVICIOS POR IDENTIFICADORES
    // =========================================================

    private Set<Servicio> obtenerServicios(Set<Long> ids) {

        validarIdentificadores(ids, "servicio");

        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }

        List<Servicio> encontrados = servicioRepository.findAllById(ids);

        if (encontrados.size() != ids.size()) {
            throw new IllegalArgumentException(
                    "Uno o varios servicios seleccionados no existen");
        }

        return new HashSet<>(encontrados);
    }

    // =========================================================
    // OBTENER CATEGORÍAS POR IDENTIFICADORES
    // =========================================================

    private Set<Categoria> obtenerCategorias(Set<Long> ids) {

        validarIdentificadores(ids, "categoría");

        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }

        List<Categoria> encontrados = categoriaRepository.findAllById(ids);

        if (encontrados.size() != ids.size()) {
            throw new IllegalArgumentException(
                    "Una o varias categorías seleccionadas no existen");
        }

        return new HashSet<>(encontrados);
    }

    // =========================================================
    // VALIDAR IDENTIFICADORES DE ASOCIACIONES
    // =========================================================

    private void validarIdentificadores(
            Set<Long> ids,
            String tipo) {

        if (ids == null) {
            return;
        }

        boolean contieneInvalido = ids.stream()
                .anyMatch(id -> id == null || id <= 0);

        if (contieneInvalido) {
            throw new IllegalArgumentException(
                    "Se recibió un identificador de "
                            + tipo + " inválido");
        }
    }

    // =========================================================
    // LISTAR OPCIONES PARA LOS SELECTORES
    // =========================================================

    @Transactional(readOnly = true)
    public Map<String, List<PromocionOpcionDTO>> listarOpciones() {

        List<PromocionOpcionDTO> productos = productoRepository.findByEstadoIgnoreCase(ACTIVO)
                .stream()
                .map(producto -> new PromocionOpcionDTO(
                        producto.getId(),
                        producto.getNombre()))
                .sorted(Comparator.comparing(
                        (PromocionOpcionDTO opcion) -> opcion.getNombre(),
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        List<PromocionOpcionDTO> servicios = servicioRepository.findByEstadoIgnoreCase(ACTIVO)
                .stream()
                .map(servicio -> new PromocionOpcionDTO(
                        servicio.getId(),
                        servicio.getNombre()))
                .sorted(Comparator.comparing(
                        (PromocionOpcionDTO opcion) -> opcion.getNombre(),
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        List<PromocionOpcionDTO> categorias = categoriaRepository.findByEstadoIgnoreCase(ACTIVO)
                .stream()
                .map(categoria -> new PromocionOpcionDTO(
                        categoria.getId(),
                        categoria.getNombre()))
                .sorted(Comparator.comparing(
                        (PromocionOpcionDTO opcion) -> opcion.getNombre(),
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        return Map.of(
                "productos", productos,
                "servicios", servicios,
                "categorias", categorias);
    }

    // =========================================================
    // CONVERTIR ENTIDAD A RESPONSE DTO
    // =========================================================

    private PromocionResponseDTO convertirAResponseDTO(
            Promocion promocion) {

        PromocionResponseDTO dto = new PromocionResponseDTO();

        dto.setId(promocion.getId());
        dto.setNombre(promocion.getNombre());
        dto.setDescripcion(promocion.getDescripcion());
        dto.setAlcance(promocion.getAlcance());
        dto.setTipoDescuento(promocion.getTipoDescuento());
        dto.setValorDescuento(promocion.getValorDescuento());
        dto.setFechaInicio(promocion.getFechaInicio());
        dto.setFechaFin(promocion.getFechaFin());
        dto.setEstado(promocion.getEstado());
        dto.setFechaCreacion(promocion.getFechaCreacion());
        dto.setFechaActualizacion(promocion.getFechaActualizacion());

        if (promocion.getUsuarioCreacion() != null) {
            dto.setUsuarioCreacion(
                    promocion.getUsuarioCreacion().getUsername());
        }

        dto.setProductos(
                convertirProductos(promocion.getProductos()));

        dto.setServicios(
                convertirServicios(promocion.getServicios()));

        dto.setCategorias(
                convertirCategorias(promocion.getCategorias()));

        return dto;
    }

    // =========================================================
    // CONVERTIR PRODUCTOS A OPCIONES
    // =========================================================

    private List<PromocionOpcionDTO> convertirProductos(
            Set<Producto> productos) {

        if (productos == null || productos.isEmpty()) {
            return new ArrayList<>();
        }

        return productos.stream()
                .map(producto -> new PromocionOpcionDTO(
                        producto.getId(),
                        producto.getNombre()))
                .sorted(Comparator.comparing(
                        (PromocionOpcionDTO opcion) -> opcion.getNombre(),
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    // =========================================================
    // CONVERTIR SERVICIOS A OPCIONES
    // =========================================================

    private List<PromocionOpcionDTO> convertirServicios(
            Set<Servicio> servicios) {

        if (servicios == null || servicios.isEmpty()) {
            return new ArrayList<>();
        }

        return servicios.stream()
                .map(servicio -> new PromocionOpcionDTO(
                        servicio.getId(),
                        servicio.getNombre()))
                .sorted(Comparator.comparing(
                        (PromocionOpcionDTO opcion) -> opcion.getNombre(),
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    // =========================================================
    // CONVERTIR CATEGORÍAS A OPCIONES
    // =========================================================

    private List<PromocionOpcionDTO> convertirCategorias(
            Set<Categoria> categorias) {

        if (categorias == null || categorias.isEmpty()) {
            return new ArrayList<>();
        }

        return categorias.stream()
                .map(categoria -> new PromocionOpcionDTO(
                        categoria.getId(),
                        categoria.getNombre()))
                .sorted(Comparator.comparing(
                        (PromocionOpcionDTO opcion) -> opcion.getNombre(),
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    // =========================================================
    // VALIDAR NOMBRE DUPLICADO
    // =========================================================

    private void validarNombreDuplicado(
            String nombre,
            Long id) {

        boolean duplicado;

        if (id == null) {

            duplicado = promocionRepository
                    .existsByNombreIgnoreCase(nombre);

        } else {

            duplicado = promocionRepository
                    .existsByNombreIgnoreCaseAndIdNot(nombre, id);
        }

        if (duplicado) {
            throw new IllegalArgumentException(
                    "Ya existe una promoción con ese nombre");
        }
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

        promocion.setEstado(ACTIVO);

        validarPromocion(promocion);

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
                .filter(promocion -> aplicaPromocion(
                        promocion,
                        producto,
                        servicio))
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