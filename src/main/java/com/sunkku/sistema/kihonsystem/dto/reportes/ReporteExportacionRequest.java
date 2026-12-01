
package com.sunkku.sistema.kihonsystem.dto.reportes;

import java.time.LocalDate;
import java.util.Map;

public record ReporteExportacionRequest(
        LocalDate fechaInicio,
        LocalDate fechaFin,
        Map<String, String> graficos) {
}
