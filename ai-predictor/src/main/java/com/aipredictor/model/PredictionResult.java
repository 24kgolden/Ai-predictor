package com.aipredictor.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ============================================================
 * MODELO: PredictionResult
 * ============================================================
 *
 * Encapsula el resultado de una predicción realizada por el modelo.
 * Incluye el valor predicho, el intervalo de confianza y metadatos
 * útiles para el cliente REST o la consola.
 *
 * Patrón: DTO (Data Transfer Object) - usado para devolver
 * resultados enriquecidos desde el servicio/API.
 * ============================================================
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResult {

    /** Valor de X ingresado por el usuario */
    @JsonProperty("inputX")
    private double inputX;

    /** Valor Y predicho por el modelo: ŷ = slope * x + intercept */
    @JsonProperty("predictedY")
    private double predictedY;

    /** Ecuación usada para la predicción */
    @JsonProperty("equation")
    private String equation;

    /** R² del modelo que generó esta predicción */
    @JsonProperty("modelRSquared")
    private double modelRSquared;

    /** Calidad interpretada del modelo */
    @JsonProperty("modelQuality")
    private String modelQuality;

    /**
     * Límite inferior del intervalo de confianza (~95%).
     * Calculado como: predictedY - 2 * sqrt(MSE)
     */
    @JsonProperty("confidenceLow")
    private double confidenceLow;

    /**
     * Límite superior del intervalo de confianza (~95%).
     * Calculado como: predictedY + 2 * sqrt(MSE)
     */
    @JsonProperty("confidenceHigh")
    private double confidenceHigh;

    /** Timestamp de la predicción */
    @JsonProperty("predictedAt")
    private String predictedAt;

    /**
     * Factory method: crea un PredictionResult completo a partir
     * del modelo entrenado y el valor de entrada.
     *
     * @param x     valor de entrada
     * @param model modelo entrenado
     * @return PredictionResult completo
     */
    public static PredictionResult from(double x, LinearRegressionModel model) {
        double predicted = model.predict(x);
        double margin    = 2.0 * Math.sqrt(model.getMse()); // ~95% de confianza

        return PredictionResult.builder()
            .inputX(x)
            .predictedY(predicted)
            .equation(model.getEquation())
            .modelRSquared(model.getRSquared())
            .modelQuality(model.getModelQuality())
            .confidenceLow(predicted  - margin)
            .confidenceHigh(predicted + margin)
            .predictedAt(LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
            .build();
    }

    /**
     * Representación de texto para mostrar en consola.
     */
    @Override
    public String toString() {
        return String.format(
            "\n┌─ RESULTADO DE PREDICCIÓN ──────────────────┐\n" +
            "│  Entrada (X)    : %-10.4f               │\n" +
            "│  Predicción (Ŷ) : %-10.4f               │\n" +
            "│  Intervalo 95%%  : [%.4f, %.4f]     │\n" +
            "│  Ecuación       : %-28s │\n" +
            "│  Calidad (R²)   : %.4f - %-16s │\n" +
            "│  Generado       : %-28s │\n" +
            "└────────────────────────────────────────────┘",
            inputX, predictedY,
            confidenceLow, confidenceHigh,
            equation,
            modelRSquared, modelQuality,
            predictedAt
        );
    }
}
