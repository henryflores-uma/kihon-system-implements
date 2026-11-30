
package com.sunkku.sistema.kihonsystem.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.sunkku.sistema.kihonsystem.config.SupabaseConfig;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class SupabaseStorageService {

        private final SupabaseConfig supabaseConfig;
        private final ObjectMapper objectMapper;
        private final HttpClient httpClient = HttpClient.newHttpClient();

        private static final String BUCKET = "sunkku-storage";

        private static final int DURACION_URL_SEGUNDOS = 3600;

        private static final long TAMANO_MAXIMO_IMAGEN = 5L * 1024 * 1024;

        private static final long TAMANO_MAXIMO_PDF = 10L * 1024 * 1024;

        public SupabaseStorageService(
                        SupabaseConfig supabaseConfig,
                        ObjectMapper objectMapper) {

                this.supabaseConfig = supabaseConfig;
                this.objectMapper = objectMapper;
        }

        /**
         * Sube una imagen de producto a Supabase Storage.
         */
        public String subirImagenProducto(
                        MultipartFile archivo,
                        Long productoId) throws IOException, InterruptedException {

                validarArchivoImagen(archivo);
                validarIdentificador(productoId, "producto");

                String nombreArchivo = obtenerNombreArchivo(archivo);

                String ruta = "productos/" + productoId + "/" + nombreArchivo;

                subirArchivo(
                                archivo.getBytes(),
                                archivo.getContentType(),
                                ruta);

                return ruta;
        }

        /**
         * Sube una imagen de servicio a Supabase Storage.
         */
        public String subirImagenServicio(
                        MultipartFile archivo,
                        Long servicioId) throws IOException, InterruptedException {

                validarArchivoImagen(archivo);
                validarIdentificador(servicioId, "servicio");

                String nombreArchivo = obtenerNombreArchivo(archivo);

                String ruta = "servicios/" + servicioId + "/" + nombreArchivo;

                subirArchivo(
                                archivo.getBytes(),
                                archivo.getContentType(),
                                ruta);

                return ruta;
        }

        /**
         * Sube un comprobante PDF generado por el backend.
         *
         * Devuelve la ruta relativa que debe almacenarse
         * en comprobantes.ruta_pdf.
         */
        public String subirPdfComprobante(
                        byte[] archivoPdf,
                        Long ventaId) throws IOException, InterruptedException {

                validarIdentificador(ventaId, "venta");
                validarArchivoPdf(archivoPdf);

                String nombreArchivo = UUID.randomUUID() + ".pdf";

                String ruta = "comprobantes/"
                                + ventaId
                                + "/"
                                + nombreArchivo;

                subirArchivo(
                                archivoPdf,
                                "application/pdf",
                                ruta);

                return ruta;
        }

        /**
         * Sube un archivo al bucket privado de Supabase Storage.
         */
        private void subirArchivo(
                        byte[] contenido,
                        String tipoContenido,
                        String ruta) throws IOException, InterruptedException {

                validarRuta(ruta);

                String rutaCodificada = codificarRuta(ruta);

                String url = obtenerBaseUrl()
                                + "/storage/v1/object/"
                                + BUCKET
                                + "/"
                                + rutaCodificada;

                HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .header(
                                                HttpHeaders.AUTHORIZATION,
                                                "Bearer " + supabaseConfig.getSecretKey())
                                .header(
                                                "apikey",
                                                supabaseConfig.getSecretKey())
                                .header(
                                                HttpHeaders.CONTENT_TYPE,
                                                tipoContenido)
                                .header("x-upsert", "true")
                                .PUT(HttpRequest.BodyPublishers.ofByteArray(contenido))
                                .build();

                HttpResponse<String> response = httpClient.send(
                                request,
                                HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() < 200
                                || response.statusCode() >= 300) {

                        throw new RuntimeException(
                                        "Error al subir el archivo a Supabase Storage. "
                                                        + "Código: " + response.statusCode()
                                                        + " - " + response.body());
                }
        }

        /**
         * Genera una URL firmada temporal para acceder
         * a un archivo almacenado en el bucket privado.
         */
        public String generarUrlFirmada(
                        String ruta) throws IOException, InterruptedException {

                validarRuta(ruta);

                String rutaCodificada = codificarRuta(ruta);

                String url = obtenerBaseUrl()
                                + "/storage/v1/object/sign/"
                                + BUCKET
                                + "/"
                                + rutaCodificada;

                String cuerpoJson = """
                                {
                                    "expiresIn": %d
                                }
                                """.formatted(DURACION_URL_SEGUNDOS);

                HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .header(
                                                HttpHeaders.AUTHORIZATION,
                                                "Bearer " + supabaseConfig.getSecretKey())
                                .header(
                                                "apikey",
                                                supabaseConfig.getSecretKey())
                                .header(
                                                HttpHeaders.CONTENT_TYPE,
                                                "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                                cuerpoJson,
                                                StandardCharsets.UTF_8))
                                .build();

                HttpResponse<String> response = httpClient.send(
                                request,
                                HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() < 200
                                || response.statusCode() >= 300) {

                        throw new RuntimeException(
                                        "Error al generar la URL firmada de Supabase Storage. "
                                                        + "Código: " + response.statusCode()
                                                        + " - " + response.body());
                }

                JsonNode respuesta = objectMapper.readTree(response.body());

                JsonNode nodoUrl = respuesta.get("signedURL");

                if (nodoUrl == null
                                || nodoUrl.isNull()
                                || nodoUrl.asString().isBlank()) {

                        throw new RuntimeException(
                                        "Supabase no devolvió una URL firmada válida.");
                }

                String urlFirmada = nodoUrl.asString();

                if (urlFirmada.startsWith("http://")
                                || urlFirmada.startsWith("https://")) {

                        return urlFirmada;
                }

                String baseStorage = obtenerBaseUrl() + "/storage/v1";

                if (urlFirmada.startsWith("/")) {
                        return baseStorage + urlFirmada;
                }

                return baseStorage + "/" + urlFirmada;
        }

        /**
         * Descarga un archivo privado desde Supabase Storage.
         */
        public byte[] descargarArchivo(String ruta)
                        throws IOException, InterruptedException {

                validarRuta(ruta);

                String rutaCodificada = codificarRuta(ruta);

                String url = obtenerBaseUrl()
                                + "/storage/v1/object/"
                                + BUCKET
                                + "/"
                                + rutaCodificada;

                HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .header(
                                                HttpHeaders.AUTHORIZATION,
                                                "Bearer " + supabaseConfig.getSecretKey())
                                .header(
                                                "apikey",
                                                supabaseConfig.getSecretKey())
                                .GET()
                                .build();

                HttpResponse<byte[]> response = httpClient.send(
                                request,
                                HttpResponse.BodyHandlers.ofByteArray());

                if (response.statusCode() < 200
                                || response.statusCode() >= 300) {

                        throw new IllegalStateException(
                                        "Error al descargar el archivo de Supabase Storage. "
                                                        + "Código: " + response.statusCode());
                }

                return response.body();
        }

        /**
         * Elimina un archivo del bucket privado de Supabase Storage.
         */
        public void eliminarArchivo(String ruta)
                        throws IOException, InterruptedException {

                validarRuta(ruta);

                String rutaCodificada = codificarRuta(ruta);

                String url = obtenerBaseUrl()
                                + "/storage/v1/object/"
                                + BUCKET
                                + "/"
                                + rutaCodificada;

                HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .header(
                                                HttpHeaders.AUTHORIZATION,
                                                "Bearer " + supabaseConfig.getSecretKey())
                                .header(
                                                "apikey",
                                                supabaseConfig.getSecretKey())
                                .DELETE()
                                .build();

                HttpResponse<String> response = httpClient.send(
                                request,
                                HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() < 200
                                || response.statusCode() >= 300) {

                        throw new IllegalStateException(
                                        "No se pudo eliminar el archivo de Supabase Storage. "
                                                        + "Código: " + response.statusCode());
                }
        }

        /**
         * Valida una imagen antes de subirla.
         */
        private void validarArchivoImagen(MultipartFile archivo) {

                if (archivo == null || archivo.isEmpty()) {
                        throw new IllegalArgumentException(
                                        "El archivo de imagen está vacío.");
                }

                if (archivo.getSize() > TAMANO_MAXIMO_IMAGEN) {
                        throw new IllegalArgumentException(
                                        "La imagen no puede superar los 5 MB.");
                }

                String tipoContenido = archivo.getContentType();

                if (tipoContenido == null
                                || !(tipoContenido.equalsIgnoreCase("image/jpeg")
                                                || tipoContenido.equalsIgnoreCase("image/png")
                                                || tipoContenido.equalsIgnoreCase("image/webp"))) {

                        throw new IllegalArgumentException(
                                        "Formato de imagen no permitido. "
                                                        + "Utiliza JPG, PNG o WEBP.");
                }
        }

        /**
         * Valida el contenido de un archivo PDF.
         */
        private void validarArchivoPdf(byte[] archivoPdf) {

                if (archivoPdf == null || archivoPdf.length == 0) {
                        throw new IllegalArgumentException(
                                        "El archivo PDF está vacío.");
                }

                if (archivoPdf.length > TAMANO_MAXIMO_PDF) {
                        throw new IllegalArgumentException(
                                        "El comprobante PDF no puede superar los 10 MB.");
                }

                // Firma inicial de un archivo PDF: %PDF-
                byte[] firmaPdf = {
                                0x25, 0x50, 0x44, 0x46, 0x2D
                };

                if (archivoPdf.length < firmaPdf.length) {
                        throw new IllegalArgumentException(
                                        "El archivo PDF no es válido.");
                }

                for (int i = 0; i < firmaPdf.length; i++) {

                        if (archivoPdf[i] != firmaPdf[i]) {
                                throw new IllegalArgumentException(
                                                "El contenido del archivo no corresponde a un PDF.");
                        }
                }
        }

        /**
         * Valida los identificadores de las entidades.
         */
        private void validarIdentificador(
                        Long id,
                        String entidad) {

                if (id == null || id <= 0) {
                        throw new IllegalArgumentException(
                                        "El identificador de " + entidad + " no es válido.");
                }
        }

        /**
         * Evita rutas vacías, rutas absolutas y segmentos de navegación.
         */
        private void validarRuta(String ruta) {

                if (ruta == null
                                || ruta.isBlank()
                                || ruta.startsWith("/")
                                || ruta.contains("\\")
                                || ruta.contains("..")
                                || ruta.contains("//")) {

                        throw new IllegalArgumentException(
                                        "La ruta del archivo no es válida.");
                }
        }

        /**
         * Obtiene únicamente el nombre del archivo original.
         */
        private String obtenerNombreArchivo(MultipartFile archivo) {

                String nombreArchivo = archivo.getOriginalFilename();

                if (nombreArchivo == null || nombreArchivo.isBlank()) {
                        throw new IllegalArgumentException(
                                        "El nombre del archivo no es válido.");
                }

                nombreArchivo = nombreArchivo.replace("\\", "/");

                nombreArchivo = nombreArchivo.substring(
                                nombreArchivo.lastIndexOf('/') + 1);

                if (nombreArchivo.isBlank()
                                || nombreArchivo.equals(".")
                                || nombreArchivo.equals("..")) {

                        throw new IllegalArgumentException(
                                        "El nombre del archivo no es válido.");
                }

                return nombreArchivo;
        }

        /**
         * Codifica cada segmento de la ruta preservando las barras.
         */
        private String codificarRuta(String ruta) {

                String[] segmentos = ruta.split("/");

                StringBuilder rutaCodificada = new StringBuilder();

                for (String segmento : segmentos) {

                        if (rutaCodificada.length() > 0) {
                                rutaCodificada.append("/");
                        }

                        rutaCodificada.append(
                                        URLEncoder.encode(
                                                        segmento,
                                                        StandardCharsets.UTF_8).replace("+", "%20"));
                }

                return rutaCodificada.toString();
        }

        /**
         * Obtiene la URL base sin barras finales.
         */
        private String obtenerBaseUrl() {

                return supabaseConfig.getUrl().replaceAll("/+$", "");
        }

        public String getSupabaseUrl() {
                return supabaseConfig.getUrl();
        }

        public String getBucket() {
                return BUCKET;
        }
}
