
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteVentasDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteIngresosDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteClientesDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteInscripcionesDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteInventarioDTO;

import com.sunkku.sistema.kihonsystem.repository.reportes.ReporteVentasRepository;
import com.sunkku.sistema.kihonsystem.repository.reportes.ReporteIngresosRepository;
import com.sunkku.sistema.kihonsystem.repository.reportes.ReporteClientesRepository;
import com.sunkku.sistema.kihonsystem.repository.reportes.ReporteInscripcionesRepository;
import com.sunkku.sistema.kihonsystem.repository.reportes.ReporteInventarioRepository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReporteService {

        private final ReporteVentasRepository ventasRepository;
        private final ReporteIngresosRepository ingresosRepository;
        private final ReporteClientesRepository clientesRepository;
        private final ReporteInscripcionesRepository inscripcionesRepository;
        private final ReporteInventarioRepository inventarioRepository;

        public ReporteService(
                        ReporteVentasRepository ventasRepository,
                        ReporteIngresosRepository ingresosRepository,
                        ReporteClientesRepository clientesRepository,
                        ReporteInscripcionesRepository inscripcionesRepository,
                        ReporteInventarioRepository inventarioRepository) {

                this.ventasRepository = ventasRepository;
                this.ingresosRepository = ingresosRepository;
                this.clientesRepository = clientesRepository;
                this.inscripcionesRepository = inscripcionesRepository;
                this.inventarioRepository = inventarioRepository;
        }

        // =========================================================
        // VALIDACIÓN DEL PERÍODO
        // =========================================================

        private void validarPeriodo(LocalDate fechaInicio, LocalDate fechaFin) {

                if (fechaInicio == null || fechaFin == null) {
                        throw new IllegalArgumentException(
                                        "Debes indicar la fecha inicial y final del reporte");
                }

                if (fechaInicio.isAfter(fechaFin)) {
                        throw new IllegalArgumentException(
                                        "La fecha inicial no puede ser posterior a la fecha final");
                }
        }

        private LocalDateTime inicio(LocalDate fecha) {
                return fecha.atStartOfDay();
        }

        private LocalDateTime fin(LocalDate fecha) {
                return fecha.atTime(23, 59, 59, 999999999);
        }

        // =========================================================
        // 1. REPORTE DE VENTAS
        // =========================================================

        public ReporteVentasDTO obtenerReporteVentas(
                        LocalDate fechaInicio,
                        LocalDate fechaFin) {

                validarPeriodo(fechaInicio, fechaFin);

                LocalDateTime desde = inicio(fechaInicio);
                LocalDateTime hasta = fin(fechaFin);

                // Indicadores generales
                List<Object[]> filasIndicadores = ventasRepository.obtenerIndicadoresVentas(desde, hasta);

                Object[] datosIndicadores = filasIndicadores.isEmpty()
                                ? new Object[0]
                                : filasIndicadores.get(0);

                ReporteVentasDTO.Indicadores indicadores = new ReporteVentasDTO.Indicadores(
                                numeroLong(datosIndicadores, 0),
                                numeroDecimal(datosIndicadores, 1),
                                numeroDecimal(datosIndicadores, 2),
                                numeroDecimal(datosIndicadores, 3),
                                numeroDecimal(datosIndicadores, 4));

                // Ventas por mes
                List<Object[]> ventasMensuales = ventasRepository.obtenerVentasPorMes(desde, hasta);

                Map<String, Object[]> mapaVentas = crearMapaPorPeriodo(ventasMensuales);

                List<ReporteVentasDTO.VentaMensual> ventasPorMes = new ArrayList<>();

                for (YearMonth mes : obtenerMeses(fechaInicio, fechaFin)) {

                        String periodo = mes.toString();
                        Object[] fila = mapaVentas.get(periodo);

                        ventasPorMes.add(
                                        new ReporteVentasDTO.VentaMensual(
                                                        periodo,
                                                        fila == null ? 0L : numeroLong(fila, 1),
                                                        fila == null ? BigDecimal.ZERO : numeroDecimal(fila, 2)));
                }

                // Productos más vendidos
                List<ReporteVentasDTO.ProductoVendido> productos = ventasRepository
                                .obtenerProductosMasVendidos(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteVentasDTO.ProductoVendido(
                                                numeroLong(fila, 0),
                                                texto(fila, 1),
                                                numeroLong(fila, 2),
                                                numeroDecimal(fila, 3)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteVentasDTO.ProductoVendido producto) -> producto
                                                                                .cantidadVendida())
                                                                .reversed())
                                .toList();

                // Servicios más vendidos
                List<ReporteVentasDTO.ServicioVendido> servicios = ventasRepository
                                .obtenerServiciosMasVendidos(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteVentasDTO.ServicioVendido(
                                                numeroLong(fila, 0),
                                                texto(fila, 1),
                                                numeroLong(fila, 2),
                                                numeroDecimal(fila, 3)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteVentasDTO.ServicioVendido servicio) -> servicio
                                                                                .cantidadVendida())
                                                                .reversed())
                                .toList();

                // Venta de mayor importe
                ReporteVentasDTO.VentaDestacada ventaMayor = ventasRepository.obtenerVentaMayorImporte(desde, hasta)
                                .stream()
                                .findFirst()
                                .map(fila -> new ReporteVentasDTO.VentaDestacada(
                                                numeroLong(fila, 0),
                                                fechaHora(fila, 1),
                                                numeroDecimal(fila, 2)))
                                .orElse(null);

                // Venta de menor importe
                ReporteVentasDTO.VentaDestacada ventaMenor = ventasRepository.obtenerVentaMenorImporte(desde, hasta)
                                .stream()
                                .findFirst()
                                .map(fila -> new ReporteVentasDTO.VentaDestacada(
                                                numeroLong(fila, 0),
                                                fechaHora(fila, 1),
                                                numeroDecimal(fila, 2)))
                                .orElse(null);

                return new ReporteVentasDTO(
                                fechaInicio,
                                fechaFin,
                                indicadores,
                                ventasPorMes,
                                productos,
                                servicios,
                                ventaMayor,
                                ventaMenor);
        }

        // =========================================================
        // 2. REPORTE DE INGRESOS
        // =========================================================

        public ReporteIngresosDTO obtenerReporteIngresos(
                        LocalDate fechaInicio,
                        LocalDate fechaFin) {

                validarPeriodo(fechaInicio, fechaFin);

                LocalDateTime desde = inicio(fechaInicio);
                LocalDateTime hasta = fin(fechaFin);

                // Indicadores
                List<Object[]> filasIndicadores = ingresosRepository.obtenerIndicadoresIngresos(desde, hasta);

                Object[] datosIndicadores = filasIndicadores.isEmpty()
                                ? new Object[0]
                                : filasIndicadores.get(0);

                ReporteIngresosDTO.Indicadores indicadores = new ReporteIngresosDTO.Indicadores(
                                numeroLong(datosIndicadores, 0),
                                numeroDecimal(datosIndicadores, 1),
                                numeroDecimal(datosIndicadores, 2),
                                numeroDecimal(datosIndicadores, 3),
                                numeroDecimal(datosIndicadores, 4));

                // Ingresos mensuales
                List<Object[]> ingresosMensuales = ingresosRepository.obtenerIngresosPorMes(desde, hasta);

                Map<String, Object[]> mapaIngresos = crearMapaPorPeriodo(ingresosMensuales);

                List<ReporteIngresosDTO.IngresoMensual> ingresosPorMes = new ArrayList<>();

                for (YearMonth mes : obtenerMeses(fechaInicio, fechaFin)) {

                        String periodo = mes.toString();
                        Object[] fila = mapaIngresos.get(periodo);

                        ingresosPorMes.add(
                                        new ReporteIngresosDTO.IngresoMensual(
                                                        periodo,
                                                        fila == null ? 0L : numeroLong(fila, 1),
                                                        fila == null ? BigDecimal.ZERO : numeroDecimal(fila, 2)));
                }

                // Ingresos por forma de pago
                List<ReporteIngresosDTO.IngresoPorFormaPago> formasPago = ingresosRepository
                                .obtenerIngresosPorFormaPago(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteIngresosDTO.IngresoPorFormaPago(
                                                numeroLong(fila, 0),
                                                texto(fila, 1),
                                                numeroLong(fila, 2),
                                                numeroDecimal(fila, 3)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteIngresosDTO.IngresoPorFormaPago formaPago) -> formaPago
                                                                                .importeRecaudado())
                                                                .reversed())
                                .toList();

                // Pago de mayor importe
                ReporteIngresosDTO.PagoDestacado pagoMayor = ingresosRepository.obtenerPagoMayorImporte(desde, hasta)
                                .stream()
                                .findFirst()
                                .map(fila -> new ReporteIngresosDTO.PagoDestacado(
                                                numeroLong(fila, 0),
                                                numeroLong(fila, 1),
                                                fechaHora(fila, 2),
                                                numeroDecimal(fila, 3),
                                                texto(fila, 4)))
                                .orElse(null);

                // Pago de menor importe
                ReporteIngresosDTO.PagoDestacado pagoMenor = ingresosRepository.obtenerPagoMenorImporte(desde, hasta)
                                .stream()
                                .findFirst()
                                .map(fila -> new ReporteIngresosDTO.PagoDestacado(
                                                numeroLong(fila, 0),
                                                numeroLong(fila, 1),
                                                fechaHora(fila, 2),
                                                numeroDecimal(fila, 3),
                                                texto(fila, 4)))
                                .orElse(null);

                return new ReporteIngresosDTO(
                                fechaInicio,
                                fechaFin,
                                indicadores,
                                ingresosPorMes,
                                formasPago,
                                pagoMayor,
                                pagoMenor);
        }

        // =========================================================
        // 3. REPORTE DE CLIENTES
        // =========================================================

        public ReporteClientesDTO obtenerReporteClientes(
                        LocalDate fechaInicio,
                        LocalDate fechaFin) {

                validarPeriodo(fechaInicio, fechaFin);

                LocalDateTime desde = inicio(fechaInicio);
                LocalDateTime hasta = fin(fechaFin);

                // Indicadores generales
                List<Object[]> filasIndicadores = clientesRepository.obtenerIndicadoresClientes(desde, hasta);
                Object[] datosIndicadores = filasIndicadores.isEmpty() ? new Object[0] : filasIndicadores.getFirst();

                ReporteClientesDTO.Indicadores indicadores = new ReporteClientesDTO.Indicadores(
                                numeroLong(datosIndicadores, 0),
                                numeroLong(datosIndicadores, 1),
                                numeroLong(datosIndicadores, 2),
                                numeroLong(datosIndicadores, 3));

                // Clientes registrados por mes
                List<Object[]> clientesMensuales = clientesRepository.obtenerClientesPorMes(desde, hasta);

                Map<String, Object[]> mapaClientes = crearMapaPorPeriodo(clientesMensuales);

                List<ReporteClientesDTO.ClienteMensual> clientesPorMes = new ArrayList<>();

                for (YearMonth mes : obtenerMeses(fechaInicio, fechaFin)) {

                        String periodo = mes.toString();
                        Object[] fila = mapaClientes.get(periodo);

                        clientesPorMes.add(
                                        new ReporteClientesDTO.ClienteMensual(
                                                        periodo,
                                                        fila == null ? 0L : numeroLong(fila, 1)));
                }

                List<ReporteClientesDTO.ClientePorFrecuenciaCompra> frecuencias = clientesRepository
                                .obtenerClientesPorFrecuenciaCompra(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteClientesDTO.ClientePorFrecuenciaCompra(
                                                texto(fila, 0),
                                                numeroLong(fila, 1)))
                                .toList();

                // Distribución por género
                List<ReporteClientesDTO.ClientePorGenero> generos = clientesRepository.obtenerClientesPorGenero(hasta)
                                .stream()
                                .map(fila -> new ReporteClientesDTO.ClientePorGenero(
                                                texto(fila, 0),
                                                numeroLong(fila, 1)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteClientesDTO.ClientePorGenero genero) -> genero
                                                                                .cantidadClientes())
                                                                .reversed())
                                .toList();

                // Distribución por estado
                List<ReporteClientesDTO.ClientePorEstado> estados = clientesRepository.obtenerClientesPorEstado(hasta)
                                .stream()
                                .map(fila -> new ReporteClientesDTO.ClientePorEstado(
                                                texto(fila, 0),
                                                numeroLong(fila, 1)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteClientesDTO.ClientePorEstado estado) -> estado
                                                                                .cantidadClientes())
                                                                .reversed())
                                .toList();

                // Ranking mensual descendente
                List<ReporteClientesDTO.ClienteMensual> rankingMensual = clientesPorMes.stream()
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteClientesDTO.ClienteMensual mes) -> mes
                                                                                .cantidadClientes())
                                                                .reversed()
                                                                .thenComparing(
                                                                                (ReporteClientesDTO.ClienteMensual mes) -> mes
                                                                                                .periodo()))
                                .toList();

                // Mes con mayor registro
                ReporteClientesDTO.MesDestacado mesMayor = clientesPorMes.stream()
                                .max(
                                                Comparator.comparing(
                                                                (ReporteClientesDTO.ClienteMensual mes) -> mes
                                                                                .cantidadClientes())
                                                                .thenComparing(
                                                                                (ReporteClientesDTO.ClienteMensual mes) -> mes
                                                                                                .periodo()))
                                .map(mes -> new ReporteClientesDTO.MesDestacado(
                                                mes.periodo(),
                                                mes.cantidadClientes()))
                                .orElse(null);

                // Mes con menor registro
                ReporteClientesDTO.MesDestacado mesMenor = clientesPorMes.stream()
                                .min(
                                                Comparator.comparing(
                                                                (ReporteClientesDTO.ClienteMensual mes) -> mes
                                                                                .cantidadClientes())
                                                                .thenComparing(
                                                                                (ReporteClientesDTO.ClienteMensual mes) -> mes
                                                                                                .periodo(),
                                                                                Comparator.reverseOrder()))
                                .map(mes -> new ReporteClientesDTO.MesDestacado(
                                                mes.periodo(),
                                                mes.cantidadClientes()))
                                .orElse(null);

                return new ReporteClientesDTO(
                                fechaInicio,
                                fechaFin,
                                indicadores,
                                clientesPorMes,
                                frecuencias,
                                generos,
                                estados,
                                mesMayor,
                                mesMenor,
                                rankingMensual);
        }

        // =========================================================
        // 4. REPORTE DE INSCRIPCIONES
        // =========================================================

        public ReporteInscripcionesDTO obtenerReporteInscripciones(
                        LocalDate fechaInicio,
                        LocalDate fechaFin) {

                validarPeriodo(fechaInicio, fechaFin);

                LocalDateTime desde = inicio(fechaInicio);
                LocalDateTime hasta = fin(fechaFin);

                // Indicadores generales
                List<Object[]> filasIndicadoresInscripciones = inscripcionesRepository.obtenerIndicadoresInscripciones(desde, hasta);

                Object[] datosIndicadores = filasIndicadoresInscripciones.isEmpty()
                                ? new Object[0]
                                : filasIndicadoresInscripciones.get(0);

                ReporteInscripcionesDTO.Indicadores indicadores = new ReporteInscripcionesDTO.Indicadores(
                                numeroLong(datosIndicadores, 0),
                                numeroLong(datosIndicadores, 1),
                                numeroLong(datosIndicadores, 2),
                                numeroLong(datosIndicadores, 3),
                                numeroLong(datosIndicadores, 4),
                                numeroLong(datosIndicadores, 5),
                                numeroDecimal(datosIndicadores, 6));

                // Inscripciones por mes
                List<Object[]> inscripcionesMensuales = inscripcionesRepository.obtenerInscripcionesPorMes(desde,
                                hasta);

                Map<String, Object[]> mapaInscripciones = crearMapaPorPeriodo(inscripcionesMensuales);

                List<ReporteInscripcionesDTO.InscripcionMensual> inscripcionesPorMes = new ArrayList<>();

                for (YearMonth mes : obtenerMeses(fechaInicio, fechaFin)) {

                        String periodo = mes.toString();
                        Object[] fila = mapaInscripciones.get(periodo);

                        inscripcionesPorMes.add(
                                        new ReporteInscripcionesDTO.InscripcionMensual(
                                                        periodo,
                                                        fila == null ? 0L : numeroLong(fila, 1)));
                }

                // Inscripciones por servicio
                List<ReporteInscripcionesDTO.InscripcionPorServicio> servicios = inscripcionesRepository
                                .obtenerInscripcionesPorServicio(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteInscripcionesDTO.InscripcionPorServicio(
                                                numeroLong(fila, 0),
                                                texto(fila, 1),
                                                numeroLong(fila, 2)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInscripcionesDTO.InscripcionPorServicio servicio) -> servicio
                                                                                .cantidadInscripciones())
                                                                .reversed())
                                .toList();

                // Inscripciones por estado
                List<ReporteInscripcionesDTO.InscripcionPorEstado> estados = inscripcionesRepository
                                .obtenerInscripcionesPorEstado(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteInscripcionesDTO.InscripcionPorEstado(
                                                texto(fila, 0),
                                                numeroLong(fila, 1)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInscripcionesDTO.InscripcionPorEstado estado) -> estado
                                                                                .cantidadInscripciones())
                                                                .reversed())
                                .toList();

                // Ranking de servicios
                List<ReporteInscripcionesDTO.InscripcionPorServicio> rankingServicios = inscripcionesRepository
                                .obtenerRankingServicios(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteInscripcionesDTO.InscripcionPorServicio(
                                                numeroLong(fila, 0),
                                                texto(fila, 1),
                                                numeroLong(fila, 2)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInscripcionesDTO.InscripcionPorServicio servicio) -> servicio
                                                                                .cantidadInscripciones())
                                                                .reversed())
                                .toList();

                // Mes con mayor registro
                ReporteInscripcionesDTO.MesDestacado mesMayor = inscripcionesPorMes.stream()
                                .max(
                                                Comparator.comparing(
                                                                (ReporteInscripcionesDTO.InscripcionMensual mes) -> mes
                                                                                .cantidadInscripciones())
                                                                .thenComparing(
                                                                                (ReporteInscripcionesDTO.InscripcionMensual mes) -> mes
                                                                                                .periodo()))
                                .map(mes -> new ReporteInscripcionesDTO.MesDestacado(
                                                mes.periodo(),
                                                mes.cantidadInscripciones()))
                                .orElse(null);

                // Mes con menor registro
                ReporteInscripcionesDTO.MesDestacado mesMenor = inscripcionesPorMes.stream()
                                .min(
                                                Comparator.comparing(
                                                                (ReporteInscripcionesDTO.InscripcionMensual mes) -> mes
                                                                                .cantidadInscripciones())
                                                                .thenComparing(
                                                                                (ReporteInscripcionesDTO.InscripcionMensual mes) -> mes
                                                                                                .periodo(),
                                                                                Comparator.reverseOrder()))
                                .map(mes -> new ReporteInscripcionesDTO.MesDestacado(
                                                mes.periodo(),
                                                mes.cantidadInscripciones()))
                                .orElse(null);

                return new ReporteInscripcionesDTO(
                                fechaInicio,
                                fechaFin,
                                indicadores,
                                inscripcionesPorMes,
                                servicios,
                                estados,
                                mesMayor,
                                mesMenor,
                                rankingServicios);
        }

        // =========================================================
        // 5. REPORTE DE INVENTARIO
        // =========================================================

        public ReporteInventarioDTO obtenerReporteInventario(
                        LocalDate fechaInicio,
                        LocalDate fechaFin) {

                validarPeriodo(fechaInicio, fechaFin);

                LocalDateTime desde = inicio(fechaInicio);
                LocalDateTime hasta = fin(fechaFin);

                // Indicadores generales
                List<Object[]> filasIndicadoresInventario = inventarioRepository.obtenerIndicadoresInventario();

                Object[] datosIndicadores = filasIndicadoresInventario.isEmpty()
                                ? new Object[0]
                                : filasIndicadoresInventario.get(0);

                ReporteInventarioDTO.Indicadores indicadores = new ReporteInventarioDTO.Indicadores(
                                numeroLong(datosIndicadores, 0),
                                numeroLong(datosIndicadores, 1),
                                numeroLong(datosIndicadores, 2),
                                numeroLong(datosIndicadores, 3),
                                numeroDecimal(datosIndicadores, 4));

                // Stock actual por producto
                List<ReporteInventarioDTO.ProductoStock> stock = inventarioRepository.obtenerStockActualPorProducto()
                                .stream()
                                .map(fila -> new ReporteInventarioDTO.ProductoStock(
                                                numeroLong(fila, 0),
                                                texto(fila, 1),
                                                texto(fila, 2),
                                                texto(fila, 3),
                                                numeroLong(fila, 4),
                                                numeroLong(fila, 5)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInventarioDTO.ProductoStock producto) -> producto
                                                                                .stockActual())
                                                                .reversed())
                                .toList();

                // Productos con stock bajo.
                // Se utiliza la lista completa para conservar la categoría.
                List<ReporteInventarioDTO.ProductoStock> stockBajo = stock.stream()
                                .filter(producto -> producto.stockActual() <= producto.stockMinimo())
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInventarioDTO.ProductoStock producto) -> producto
                                                                                .stockActual()))
                                .toList();

                // Movimientos mensuales
                List<Object[]> movimientosMensuales = inventarioRepository.obtenerMovimientosPorMes(desde, hasta);

                Map<String, Object[]> mapaMovimientos = crearMapaPorPeriodo(movimientosMensuales);

                List<ReporteInventarioDTO.MovimientoMensual> movimientosPorMes = new ArrayList<>();

                for (YearMonth mes : obtenerMeses(fechaInicio, fechaFin)) {

                        String periodo = mes.toString();
                        Object[] fila = mapaMovimientos.get(periodo);

                        movimientosPorMes.add(
                                        new ReporteInventarioDTO.MovimientoMensual(
                                                        periodo,
                                                        fila == null ? 0L : numeroLong(fila, 1),
                                                        fila == null ? 0L : numeroLong(fila, 2),
                                                        fila == null ? 0L : numeroLong(fila, 3)));
                }

                // Productos con mayor rotación
                List<ReporteInventarioDTO.ProductoRotacion> rotacion = inventarioRepository
                                .obtenerProductosMayorRotacion(desde, hasta)
                                .stream()
                                .map(fila -> new ReporteInventarioDTO.ProductoRotacion(
                                                numeroLong(fila, 0),
                                                texto(fila, 1),
                                                texto(fila, 2),
                                                numeroLong(fila, 3)))
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInventarioDTO.ProductoRotacion producto) -> producto
                                                                                .cantidadVendida())
                                                                .reversed())
                                .toList();

                // Productos con menor stock
                List<ReporteInventarioDTO.ProductoStock> menorStock = stock.stream()
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInventarioDTO.ProductoStock producto) -> producto
                                                                                .stockActual()))
                                .toList();

                // Productos con mayor stock
                List<ReporteInventarioDTO.ProductoStock> mayorStock = stock.stream()
                                .sorted(
                                                Comparator.comparing(
                                                                (ReporteInventarioDTO.ProductoStock producto) -> producto
                                                                                .stockActual())
                                                                .reversed())
                                .toList();

                return new ReporteInventarioDTO(
                                fechaInicio,
                                fechaFin,
                                indicadores,
                                stock,
                                stockBajo,
                                movimientosPorMes,
                                rotacion,
                                menorStock,
                                mayorStock);
        }

        // =========================================================
        // MÉTODOS AUXILIARES
        // =========================================================

        // Genera todos los meses del período, incluyendo meses sin datos.
        private List<YearMonth> obtenerMeses(
                        LocalDate fechaInicio,
                        LocalDate fechaFin) {

                List<YearMonth> meses = new ArrayList<>();

                YearMonth actual = YearMonth.from(fechaInicio);
                YearMonth ultimo = YearMonth.from(fechaFin);

                while (!actual.isAfter(ultimo)) {
                        meses.add(actual);
                        actual = actual.plusMonths(1);
                }

                return meses;
        }

        // Convierte los resultados mensuales en un mapa por YYYY-MM.
        private Map<String, Object[]> crearMapaPorPeriodo(
                        List<Object[]> filas) {

                Map<String, Object[]> mapa = new HashMap<>();

                for (Object[] fila : filas) {
                        if (fila != null && fila.length > 0 && fila[0] != null) {
                                mapa.put(fila[0].toString(), fila);
                        }
                }

                return mapa;
        }

        // Convierte un valor numérico a Long.
        private Long numeroLong(Object[] fila, int indice) {

                if (fila == null || indice >= fila.length || fila[indice] == null) {
                        return 0L;
                }

                Object valor = fila[indice];

                if (valor instanceof Number numero) {
                        return numero.longValue();
                }

                return Long.parseLong(valor.toString());
        }

        // Convierte un valor numérico a BigDecimal.
        private BigDecimal numeroDecimal(Object[] fila, int indice) {

                if (fila == null || indice >= fila.length || fila[indice] == null) {
                        return BigDecimal.ZERO;
                }

                Object valor = fila[indice];

                if (valor instanceof BigDecimal decimal) {
                        return decimal;
                }

                if (valor instanceof Number numero) {
                        return new BigDecimal(numero.toString());
                }

                return new BigDecimal(valor.toString());
        }

        // Obtiene un texto de una fila.
        private String texto(Object[] fila, int indice) {

                if (fila == null || indice >= fila.length || fila[indice] == null) {
                        return "";
                }

                return fila[indice].toString();
        }

        // Convierte los valores de fecha devueltos por PostgreSQL.
        private LocalDateTime fechaHora(Object[] fila, int indice) {

                if (fila == null || indice >= fila.length || fila[indice] == null) {
                        return null;
                }

                Object valor = fila[indice];

                if (valor instanceof LocalDateTime fecha) {
                        return fecha;
                }

                if (valor instanceof Timestamp timestamp) {
                        return timestamp.toLocalDateTime();
                }

                if (valor instanceof java.util.Date fecha) {
                        return LocalDateTime.ofInstant(
                                        fecha.toInstant(),
                                        ZoneId.systemDefault());
                }

                return LocalDateTime.parse(
                                valor.toString().replace(" ", "T"));
        }
}
