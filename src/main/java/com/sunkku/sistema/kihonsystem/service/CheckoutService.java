
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.dto.CheckoutItemDTO;
import com.sunkku.sistema.kihonsystem.dto.CheckoutRequestDTO;
import com.sunkku.sistema.kihonsystem.dto.CheckoutResponseDTO;
import com.sunkku.sistema.kihonsystem.dto.CotizacionResponseDTO;
import com.sunkku.sistema.kihonsystem.dto.ParticipanteCheckoutDTO;

import com.sunkku.sistema.kihonsystem.model.Cliente;
import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.FormaPago;
import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.model.Persona;
import com.sunkku.sistema.kihonsystem.model.Producto;
import com.sunkku.sistema.kihonsystem.model.Servicio;
import com.sunkku.sistema.kihonsystem.model.TipoDocumento;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.ProductoRepository;
import com.sunkku.sistema.kihonsystem.repository.ServicioRepository;
import com.sunkku.sistema.kihonsystem.repository.TipoDocumentoRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CheckoutService {

        private static final String PENDIENTE = "PENDIENTE";
        private static final String ACTIVO = "ACTIVO";

        private static final String PRODUCTO = "PRODUCTO";
        private static final String SERVICIO = "SERVICIO";
        private static final String WEB = "WEB";
        private static final String RUC = "RUC";

        private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        private final ProductoRepository productoRepository;
        private final ServicioRepository servicioRepository;
        private final TipoDocumentoRepository tipoDocumentoRepository;

        private final PersonaService personaService;
        private final ClienteService clienteService;
        private final VentaService ventaService;
        private final DetalleVentaService detalleVentaService;
        private final InscripcionService inscripcionService;
        private final PagoService pagoService;
        private final FormaPagoService formaPagoService;
        private final PromocionService promocionService;
        private final ConfiguracionSistemaService configuracionSistemaService;

        public CheckoutService(
                        ProductoRepository productoRepository,
                        ServicioRepository servicioRepository,
                        TipoDocumentoRepository tipoDocumentoRepository,
                        PersonaService personaService,
                        ClienteService clienteService,
                        VentaService ventaService,
                        DetalleVentaService detalleVentaService,
                        InscripcionService inscripcionService,
                        PagoService pagoService,
                        FormaPagoService formaPagoService,
                        PromocionService promocionService,
                        ConfiguracionSistemaService configuracionSistemaService) {

                this.productoRepository = productoRepository;
                this.servicioRepository = servicioRepository;
                this.tipoDocumentoRepository = tipoDocumentoRepository;
                this.personaService = personaService;
                this.clienteService = clienteService;
                this.ventaService = ventaService;
                this.detalleVentaService = detalleVentaService;
                this.inscripcionService = inscripcionService;
                this.pagoService = pagoService;
                this.formaPagoService = formaPagoService;
                this.promocionService = promocionService;
                this.configuracionSistemaService = configuracionSistemaService;
        }

        // =========================================================
        // PROCESAR CHECKOUT
        // =========================================================

        @Transactional
        public CheckoutResponseDTO procesarCompra(
                        CheckoutRequestDTO request) {

                validarSolicitud(request);

                // 1. Identificar o registrar comprador.
                Persona comprador = obtenerOCrearComprador(
                                request.comprador());

                Cliente cliente = clienteService.obtenerOCrearCliente(
                                comprador);

                // 2. Preparar los detalles y calcular importes.
                List<DetallePreparado> detallesPreparados = new ArrayList<>();

                Map<Long, Integer> cantidadesProductos = new HashMap<>();

                // Controlar participantes repetidos por servicio.
                Map<Long, Set<Long>> participantesPorServicio = new HashMap<>();

                BigDecimal subtotalVenta = CERO;
                BigDecimal descuentoVenta = CERO;

                for (CheckoutItemDTO item : request.items()) {

                        if (item == null) {
                                throw new IllegalArgumentException(
                                                "El carrito contiene un artículo inválido");
                        }

                        String tipo = normalizarTipo(item.tipo());

                        DetallePreparado preparado;

                        if (PRODUCTO.equals(tipo)) {

                                preparado = prepararProducto(
                                                item,
                                                cantidadesProductos);

                        } else if (SERVICIO.equals(tipo)) {

                                preparado = prepararServicio(
                                                item,
                                                comprador,
                                                participantesPorServicio);

                        } else {

                                throw new IllegalArgumentException(
                                                "El tipo de artículo no es válido: " + tipo);
                        }

                        detallesPreparados.add(preparado);

                        subtotalVenta = subtotalVenta.add(
                                        preparado.subtotalBruto());

                        descuentoVenta = descuentoVenta.add(
                                        preparado.descuento());
                }

                subtotalVenta = dinero(subtotalVenta);
                descuentoVenta = dinero(descuentoVenta);

                BigDecimal totalVenta = dinero(
                                subtotalVenta.subtract(descuentoVenta));

                if (totalVenta.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new IllegalArgumentException(
                                        "El total de la compra debe ser mayor que cero");
                }

                // 3. Validar el primer pago.
                if (request.montoPago().compareTo(totalVenta) > 0) {
                        throw new IllegalArgumentException(
                                        "El monto inicial no puede superar el total de la compra");
                }

                FormaPago formaPago = formaPagoService.buscarActivaPorId(
                                request.formaPagoId());

                // 4. Calcular vencimiento de la venta.
                int horasLimite = configuracionSistemaService.obtenerHorasLimitePago();

                if (horasLimite <= 0) {
                        throw new IllegalStateException(
                                        "La configuración del plazo de pago no es válida");
                }

                LocalDateTime fechaLimite = LocalDateTime.now().plusHours(horasLimite);

                // 5. Crear venta pendiente.
                Venta venta = new Venta();

                venta.setCliente(cliente);
                venta.setEstado(PENDIENTE);
                venta.setOrigen(WEB);
                venta.setFechaLimitePago(fechaLimite);
                venta.setSubtotal(subtotalVenta);
                venta.setDescuento(descuentoVenta);
                venta.setTotal(totalVenta);

                venta = ventaService.guardar(venta);

                // 6. Registrar detalles e inscripciones.
                List<CheckoutResponseDTO.DetalleResponseDTO> detallesRespuesta = new ArrayList<>();

                for (DetallePreparado preparado : detallesPreparados) {

                        DetalleVenta detalle = preparado.detalle();

                        detalle.setVenta(venta);

                        detalle = detalleVentaService.guardar(detalle);

                        List<Long> inscripcionesIds = new ArrayList<>();

                        if (SERVICIO.equals(preparado.tipo())) {

                                for (Persona participante : preparado.participantes()) {

                                        var inscripcion = inscripcionService.registrar(
                                                        detalle.getId(),
                                                        participante.getId(),
                                                        null);

                                        inscripcionesIds.add(inscripcion.getId());
                                }
                        }

                        detallesRespuesta.add(
                                        new CheckoutResponseDTO.DetalleResponseDTO(
                                                        detalle.getId(),
                                                        preparado.tipo(),
                                                        preparado.itemId(),
                                                        preparado.nombre(),
                                                        detalle.getCantidad(),
                                                        detalle.getPrecioUnitario(),
                                                        detalle.getPromocionId(),
                                                        detalle.getPromocionNombre(),
                                                        detalle.getPromocionTipo(),
                                                        detalle.getPromocionValor(),
                                                        detalle.getDescuento(),
                                                        detalle.getSubtotal(),
                                                        inscripcionesIds));
                }

                // 7. Registrar primer pago pendiente.
                Pago pago = new Pago();

                pago.setVenta(venta);
                pago.setFormaPago(formaPago);
                pago.setMonto(request.montoPago());
                pago.setEstado(PENDIENTE);

                pago = pagoService.guardar(pago);

                // 8. Devolver resumen de compra.
                return new CheckoutResponseDTO(
                                venta.getId(),
                                comprador.getNombre() + " " + comprador.getApellido(),
                                venta.getEstado(),
                                venta.getOrigen(),
                                venta.getSubtotal(),
                                venta.getDescuento(),
                                venta.getTotal(),
                                venta.getFechaVenta(),
                                venta.getFechaLimitePago(),
                                pago.getId(),
                                pago.getEstado(),
                                pago.getMonto(),
                                formaPago.getId(),
                                detallesRespuesta);
        }

        // =========================================================
        // COTIZAR CARRITO (SIN PERSISTIR)
        // =========================================================

        @Transactional(readOnly = true)
        public CotizacionResponseDTO cotizar(
                        List<CheckoutItemDTO> items) {

                if (items == null || items.isEmpty()) {
                        throw new IllegalArgumentException(
                                        "El carrito no puede estar vacío");
                }

                BigDecimal subtotal = CERO;
                BigDecimal descuento = CERO;

                List<CotizacionResponseDTO.ItemCotizacionDTO> resultado = new ArrayList<>();

                for (CheckoutItemDTO item : items) {

                        if (item == null) {
                                throw new IllegalArgumentException(
                                                "El carrito contiene un artículo inválido");
                        }

                        String tipo = normalizarTipo(item.tipo());

                        validarCantidad(item);

                        DetallePreparado preparado;

                        if (PRODUCTO.equals(tipo)) {

                                Producto producto = productoRepository
                                                .findById(item.itemId())
                                                .orElseThrow(() -> new EntityNotFoundException(
                                                                "Producto no encontrado: " + item.itemId()));

                                if (!ACTIVO.equalsIgnoreCase(producto.getEstado())) {
                                        throw new IllegalArgumentException(
                                                        "El producto no está activo: " + producto.getNombre());
                                }

                                BigDecimal precio = dinero(producto.getPrecioVenta());

                                if (precio.compareTo(BigDecimal.ZERO) <= 0) {
                                        throw new IllegalStateException(
                                                        "El precio del producto no es válido: "
                                                                        + producto.getNombre());
                                }

                                PromocionService.ResultadoPromocion promocion = promocionService
                                                .evaluarProducto(producto, precio);

                                preparado = construirDetalle(
                                                PRODUCTO,
                                                producto.getId(),
                                                producto.getNombre(),
                                                item.cantidad(),
                                                precio,
                                                promocion,
                                                producto,
                                                null,
                                                List.of());

                        } else if (SERVICIO.equals(tipo)) {

                                Servicio servicio = servicioRepository
                                                .findById(item.itemId())
                                                .orElseThrow(() -> new EntityNotFoundException(
                                                                "Servicio no encontrado: " + item.itemId()));

                                if (!ACTIVO.equalsIgnoreCase(servicio.getEstado())) {
                                        throw new IllegalArgumentException(
                                                        "El servicio no está activo: " + servicio.getNombre());
                                }

                                BigDecimal precio = dinero(servicio.getPrecio());

                                if (precio.compareTo(BigDecimal.ZERO) <= 0) {
                                        throw new IllegalStateException(
                                                        "El precio del servicio no es válido: "
                                                                        + servicio.getNombre());
                                }

                                PromocionService.ResultadoPromocion promocion = promocionService
                                                .evaluarServicio(servicio, precio);

                                preparado = construirDetalle(
                                                SERVICIO,
                                                servicio.getId(),
                                                servicio.getNombre(),
                                                item.cantidad(),
                                                precio,
                                                promocion,
                                                null,
                                                servicio,
                                                List.of());

                        } else {

                                throw new IllegalArgumentException(
                                                "El tipo de artículo no es válido: " + tipo);
                        }

                        subtotal = subtotal.add(preparado.subtotalBruto());
                        descuento = descuento.add(preparado.descuento());

                        DetalleVenta detalle = preparado.detalle();

                        resultado.add(new CotizacionResponseDTO.ItemCotizacionDTO(
                                        preparado.tipo(),
                                        preparado.itemId(),
                                        preparado.nombre(),
                                        detalle.getCantidad(),
                                        detalle.getPrecioUnitario(),
                                        detalle.getPromocionId(),
                                        detalle.getPromocionNombre(),
                                        detalle.getPromocionTipo(),
                                        detalle.getPromocionValor(),
                                        detalle.getDescuento(),
                                        detalle.getSubtotal()));
                }

                subtotal = dinero(subtotal);
                descuento = dinero(descuento);

                BigDecimal total = dinero(subtotal.subtract(descuento));

                return new CotizacionResponseDTO(
                                subtotal,
                                descuento,
                                total,
                                resultado);
        }

        // =========================================================
        // PREPARAR PRODUCTO
        // =========================================================

        private DetallePreparado prepararProducto(
                        CheckoutItemDTO item,
                        Map<Long, Integer> cantidadesProductos) {

                validarCantidad(item);

                if (item.participantes() != null
                                && !item.participantes().isEmpty()) {

                        throw new IllegalArgumentException(
                                        "Los productos no necesitan participantes");
                }

                Producto producto = productoRepository
                                .buscarPorIdConBloqueo(item.itemId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Producto no encontrado: " + item.itemId()));

                if (!ACTIVO.equalsIgnoreCase(producto.getEstado())) {
                        throw new IllegalArgumentException(
                                        "El producto no está activo: " + producto.getNombre());
                }

                int cantidadAcumulada;

                try {

                        cantidadAcumulada = Math.addExact(
                                        cantidadesProductos.getOrDefault(
                                                        producto.getId(), 0),
                                        item.cantidad());

                } catch (ArithmeticException e) {

                        throw new IllegalArgumentException(
                                        "La cantidad total del producto es demasiado grande");
                }

                cantidadesProductos.put(
                                producto.getId(),
                                cantidadAcumulada);

                int stock = producto.getStockActual() == null
                                ? 0
                                : producto.getStockActual();

                if (stock < cantidadAcumulada) {
                        throw new IllegalArgumentException(
                                        "Stock insuficiente para el producto: "
                                                        + producto.getNombre()
                                                        + ". Disponible: " + stock
                                                        + ". Solicitado: " + cantidadAcumulada);
                }

                BigDecimal precio = dinero(producto.getPrecioVenta());

                if (precio.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new IllegalStateException(
                                        "El precio del producto no es válido: "
                                                        + producto.getNombre());
                }

                PromocionService.ResultadoPromocion promocion = promocionService.evaluarProducto(
                                producto,
                                precio);

                return construirDetalle(
                                PRODUCTO,
                                producto.getId(),
                                producto.getNombre(),
                                item.cantidad(),
                                precio,
                                promocion,
                                producto,
                                null,
                                List.of());
        }

        // =========================================================
        // PREPARAR SERVICIO
        // =========================================================

        private DetallePreparado prepararServicio(
                        CheckoutItemDTO item,
                        Persona comprador,
                        Map<Long, Set<Long>> participantesPorServicio) {

                validarCantidad(item);

                if (item.participantes() == null
                                || item.participantes().size() != item.cantidad()) {

                        throw new IllegalArgumentException(
                                        "Cada unidad de servicio debe tener exactamente "
                                                        + "un participante");
                }

                // Bloqueo de capacidad del servicio.
                Servicio servicio = servicioRepository
                                .buscarPorIdConBloqueo(item.itemId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Servicio no encontrado: " + item.itemId()));

                if (!ACTIVO.equalsIgnoreCase(servicio.getEstado())) {
                        throw new IllegalArgumentException(
                                        "El servicio no está activo: " + servicio.getNombre());
                }

                List<Persona> participantes = new ArrayList<>();

                for (ParticipanteCheckoutDTO datos : item.participantes()) {

                        if (datos == null) {
                                throw new IllegalArgumentException(
                                                "Existe un participante inválido");
                        }

                        Persona participante;

                        if (Boolean.TRUE.equals(datos.mismoComprador())) {

                                participante = comprador;

                        } else if (Boolean.FALSE.equals(datos.mismoComprador())) {

                                participante = obtenerOCrearParticipante(datos);

                        } else {

                                throw new IllegalArgumentException(
                                                "Debes indicar si el participante es el comprador");
                        }

                        validarParticipanteDuplicado(
                                        servicio.getId(),
                                        participante.getId(),
                                        participantesPorServicio);

                        participantes.add(participante);
                }

                BigDecimal precio = dinero(servicio.getPrecio());

                if (precio.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new IllegalStateException(
                                        "El precio del servicio no es válido: "
                                                        + servicio.getNombre());
                }

                PromocionService.ResultadoPromocion promocion = promocionService.evaluarServicio(
                                servicio,
                                precio);

                return construirDetalle(
                                SERVICIO,
                                servicio.getId(),
                                servicio.getNombre(),
                                item.cantidad(),
                                precio,
                                promocion,
                                null,
                                servicio,
                                participantes);
        }

        // =========================================================
        // VALIDAR PARTICIPANTES DUPLICADOS
        // =========================================================

        private void validarParticipanteDuplicado(
                        Long servicioId,
                        Long personaId,
                        Map<Long, Set<Long>> participantesPorServicio) {

                if (personaId == null) {
                        throw new IllegalStateException(
                                        "El participante no tiene un identificador válido");
                }

                Set<Long> personas = participantesPorServicio.computeIfAbsent(
                                servicioId,
                                id -> new HashSet<>());

                if (!personas.add(personaId)) {
                        throw new IllegalArgumentException(
                                        "Una misma persona no puede inscribirse dos veces "
                                                        + "al mismo servicio en una compra");
                }
        }

        // =========================================================
        // CONSTRUIR DETALLE DE VENTA
        // =========================================================

        private DetallePreparado construirDetalle(
                        String tipo,
                        Long itemId,
                        String nombre,
                        Integer cantidad,
                        BigDecimal precio,
                        PromocionService.ResultadoPromocion promocion,
                        Producto producto,
                        Servicio servicio,
                        List<Persona> participantes) {

                DetalleVenta detalle = new DetalleVenta();

                detalle.setProducto(producto);
                detalle.setServicio(servicio);
                detalle.setCantidad(cantidad);
                detalle.setPrecioUnitario(precio);

                // Importe bruto de la línea.
                BigDecimal subtotalBruto = dinero(
                                precio.multiply(BigDecimal.valueOf(cantidad)));

                // Descuento unitario.
                BigDecimal descuentoUnitario = dinero(
                                promocion.descuento());

                // Aplicar descuento a todas las unidades.
                BigDecimal descuento = dinero(
                                descuentoUnitario.multiply(
                                                BigDecimal.valueOf(cantidad)));

                if (descuento.compareTo(subtotalBruto) > 0) {
                        descuento = subtotalBruto;
                }

                // Subtotal neto después del descuento.
                BigDecimal subtotalNeto = dinero(
                                subtotalBruto.subtract(descuento));

                detalle.setDescuento(descuento);
                detalle.setSubtotal(subtotalNeto);

                // Guardar snapshot de la promoción aplicada.
                if (promocion.promocionId() != null) {

                        detalle.setPromocionId(
                                        promocion.promocionId());

                        detalle.setPromocionNombre(
                                        promocion.nombre());

                        detalle.setPromocionTipo(
                                        promocion.tipoDescuento());

                        detalle.setPromocionValor(
                                        promocion.valorDescuento());
                }

                return new DetallePreparado(
                                detalle,
                                tipo,
                                itemId,
                                nombre,
                                subtotalBruto,
                                descuento,
                                participantes);
        }

        // =========================================================
        // OBTENER O CREAR COMPRADOR
        // =========================================================

        private Persona obtenerOCrearComprador(
                        CheckoutRequestDTO.CompradorDTO datos) {

                validarDocumento(
                                datos.tipoDocumentoId(),
                                datos.numeroDocumento());

                TipoDocumento tipoDocumento = tipoDocumentoRepository
                                .findById(datos.tipoDocumentoId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Tipo de documento del comprador no encontrado"));

                String numero = datos.numeroDocumento().trim();

                var personaExistente = personaService.buscarPorDocumento(
                                tipoDocumento.getId(),
                                numero);

                if (personaExistente.isPresent()) {
                        return personaExistente.get();
                }

                validarNombreApellido(
                                datos.nombre(),
                                datos.apellido(),
                                "comprador");

                Persona persona = new Persona();

                persona.setTipoDocumento(tipoDocumento);
                persona.setNumeroDocumento(numero);
                persona.setNombre(datos.nombre().trim());
                persona.setApellido(datos.apellido().trim());
                persona.setTelefono(limpiar(datos.telefono()));
                persona.setCorreo(limpiar(datos.correo()));
                persona.setFechaNacimiento(datos.fechaNacimiento());

                return personaService.guardar(persona);
        }

        // =========================================================
        // OBTENER O CREAR PARTICIPANTE
        // =========================================================

        private Persona obtenerOCrearParticipante(
                        ParticipanteCheckoutDTO datos) {

                validarDocumento(
                                datos.tipoDocumentoId(),
                                datos.numeroDocumento());

                TipoDocumento tipoDocumento = tipoDocumentoRepository
                                .findById(datos.tipoDocumentoId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Tipo de documento del participante no encontrado"));

                if (RUC.equalsIgnoreCase(tipoDocumento.getNombre())) {
                        throw new IllegalArgumentException(
                                        "El RUC no es válido para identificar participantes");
                }

                String numero = datos.numeroDocumento().trim();

                // Buscar primero a la persona.
                var personaExistente = personaService.buscarPorDocumento(
                                tipoDocumento.getId(),
                                numero);

                if (personaExistente.isPresent()) {
                        return personaExistente.get();
                }

                // Solo exigir nombres si la persona es nueva.
                validarNombreApellido(
                                datos.nombre(),
                                datos.apellido(),
                                "participante");

                Persona persona = new Persona();

                persona.setTipoDocumento(tipoDocumento);
                persona.setNumeroDocumento(numero);
                persona.setNombre(datos.nombre().trim());
                persona.setApellido(datos.apellido().trim());
                persona.setTelefono(limpiar(datos.telefono()));
                persona.setCorreo(limpiar(datos.correo()));
                persona.setFechaNacimiento(datos.fechaNacimiento());

                return personaService.guardar(persona);
        }

        // =========================================================
        // VALIDACIONES
        // =========================================================

        private void validarSolicitud(CheckoutRequestDTO request) {

                if (request == null) {
                        throw new IllegalArgumentException(
                                        "La solicitud de compra no puede ser nula");
                }

                if (request.comprador() == null) {
                        throw new IllegalArgumentException(
                                        "Debes proporcionar los datos del comprador");
                }

                if (request.items() == null || request.items().isEmpty()) {
                        throw new IllegalArgumentException(
                                        "El carrito no puede estar vacío");
                }

                if (request.formaPagoId() == null
                                || request.formaPagoId() <= 0) {

                        throw new IllegalArgumentException(
                                        "Debes seleccionar una forma de pago");
                }

                if (request.montoPago() == null
                                || request.montoPago().compareTo(BigDecimal.ZERO) <= 0) {

                        throw new IllegalArgumentException(
                                        "El monto inicial debe ser mayor que cero");
                }

                if (request.montoPago().scale() > 2) {
                        throw new IllegalArgumentException(
                                        "El monto inicial no puede tener más de dos decimales");
                }

                validarDocumento(
                                request.comprador().tipoDocumentoId(),
                                request.comprador().numeroDocumento());

                validarNombreApellido(
                                request.comprador().nombre(),
                                request.comprador().apellido(),
                                "comprador");

                for (CheckoutItemDTO item : request.items()) {

                        if (item == null) {
                                throw new IllegalArgumentException(
                                                "El carrito contiene un artículo inválido");
                        }

                        normalizarTipo(item.tipo());
                        validarCantidad(item);
                }
        }

        private void validarCantidad(CheckoutItemDTO item) {

                if (item.itemId() == null || item.itemId() <= 0) {
                        throw new IllegalArgumentException(
                                        "El identificador del artículo no es válido");
                }

                if (item.cantidad() == null || item.cantidad() <= 0) {
                        throw new IllegalArgumentException(
                                        "La cantidad debe ser mayor que cero");
                }
        }

        private void validarDocumento(
                        Long tipoDocumentoId,
                        String numeroDocumento) {

                if (tipoDocumentoId == null || tipoDocumentoId <= 0) {
                        throw new IllegalArgumentException(
                                        "Debes seleccionar un tipo de documento");
                }

                if (numeroDocumento == null || numeroDocumento.isBlank()) {
                        throw new IllegalArgumentException(
                                        "El número de documento es obligatorio");
                }

                if (numeroDocumento.trim().length() > 30) {
                        throw new IllegalArgumentException(
                                        "El número de documento es demasiado largo");
                }
        }

        private void validarNombreApellido(
                        String nombre,
                        String apellido,
                        String tipoPersona) {

                if (nombre == null || nombre.isBlank()) {
                        throw new IllegalArgumentException(
                                        "El nombre del " + tipoPersona + " es obligatorio");
                }

                if (apellido == null || apellido.isBlank()) {
                        throw new IllegalArgumentException(
                                        "El apellido del " + tipoPersona + " es obligatorio");
                }

                if (nombre.trim().length() > 150
                                || apellido.trim().length() > 150) {

                        throw new IllegalArgumentException(
                                        "El nombre o apellido supera la longitud permitida");
                }
        }

        private String normalizarTipo(String tipo) {

                if (tipo == null || tipo.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Debes indicar el tipo de artículo");
                }

                return tipo.trim().toUpperCase(Locale.ROOT);
        }

        private String limpiar(String valor) {

                if (valor == null || valor.isBlank()) {
                        return null;
                }

                return valor.trim();
        }

        private BigDecimal dinero(BigDecimal valor) {

                if (valor == null) {
                        throw new IllegalArgumentException(
                                        "Se encontró un importe nulo");
                }

                return valor.setScale(2, RoundingMode.HALF_UP);
        }

        // =========================================================
        // ESTRUCTURA INTERNA
        // =========================================================

        private record DetallePreparado(
                        DetalleVenta detalle,
                        String tipo,
                        Long itemId,
                        String nombre,
                        BigDecimal subtotalBruto,
                        BigDecimal descuento,
                        List<Persona> participantes) {
        }
}
