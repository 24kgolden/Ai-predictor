package com.aipredictor.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * ============================================================
 * DTO: TrainingRequest
 * ============================================================
 *
 * Objeto de transferencia de datos (DTO) para recibir solicitudes
 * de entrenamiento a través de la API REST.
 *
 * El cliente envía un JSON como este:
 * {
 *   "dataPoints": [
 *     { "x": 1.0, "y": 2.5, "label": "punto1" },
 *     { "x": 2.0, "y": 4.8 },
 *     { "x": 3.0, "y": 7.1 }
 *   ]
 * }
 *
 * Se aplica validación con Bean Validation (Jakarta).
 * ============================================================
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrainingRequest {

    /**
     * Lista de puntos de datos para entrenar el modelo.
     * Mínimo 2 puntos requeridos para calcular regresión lineal.
     */
    @NotEmpty(message = "La lista de dataPoints no puede estar vacía")
    @Size(min = 2, message = "Se necesitan al menos 2 puntos para entrenar el modelo")
    @Valid
    @JsonProperty("dataPoints")
    private List<DataPoint> dataPoints;
}
