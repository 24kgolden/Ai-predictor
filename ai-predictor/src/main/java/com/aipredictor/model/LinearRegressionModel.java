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
 * MODELO: LinearRegressionModel
 * ============================================================
 *
 * Almacena el estado completo del modelo de Regresión Lineal Simple.
 *
 * La ecuación que modela es:
 *
 *     ŷ = slope * x + intercept
 *
 * Donde:
 *  - slope     (pendiente, m):   cuánto cambia Y por cada unidad de X
 *  - intercept (intersección, b): valor de Y cuando X = 0
 *
 * Métricas de calidad incluidas:
 *  - R² (R-cuadrado): qué tan bien el modelo explica la variación de Y
 *    Rango: 0.0 (pésimo) → 1.0 (perfecto)
 *  - MSE (Error Cuadrático Medio): promedio de errores al cuadrado
 *  - MAE (Error Absoluto Medio): promedio de errores absolutos
 *
 * Patrón: Entity / State Object - persiste en JSON vía Jackson
 * ============================================================
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LinearRegressionModel {

    // ─── Parámetros del Modelo ─────────────────────────────────────────────────

    /**
     * Pendiente de la recta (coeficiente de X).
     * Fórmula: slope = Σ[(xi - x̄)(yi - ȳ)] / Σ[(xi - x̄)²]
     */
    @JsonProperty("slope")
    private double slope;

    /**
     * Intersección con el eje Y cuando X = 0.
     * Fórmula: intercept = ȳ - slope * x̄
     */
    @JsonProperty("intercept")
    private double intercept;

    // ─── Métricas de Rendimiento ──────────────────────────────────────────────

    /**
     * Coeficiente de determinación R².
     * Indica qué porcentaje de la variación de Y explica el modelo.
     * R² = 1 - (SS_residual / SS_total)
     */
    @JsonProperty("rSquared")
    private double rSquared;

    /**
     * Error Cuadrático Medio (Mean Squared Error).
     * MSE = (1/n) * Σ(yi - ŷi)²
     */
    @JsonProperty("mse")
    private double mse;

    /**
     * Error Absoluto Medio (Mean Absolute Error).
     * MAE = (1/n) * Σ|yi - ŷi|
     */
    @JsonProperty("mae")
    private double mae;

    // ─── Metadatos ────────────────────────────────────────────────────────────

    /**
     * Número de puntos de datos usados en el entrenamiento.
     */
    @JsonProperty("trainingDataSize")
    private int trainingDataSize;

    /**
     * Fecha y hora del último entrenamiento (como String para JSON).
     */
    @JsonProperty("trainedAt")
    private String trainedAt;

    /**
     * Indica si el modelo ha sido entrenado al menos una vez.
     */
    @JsonProperty("trained")
    private boolean trained;

    // ─── Estadísticas del Dataset ─────────────────────────────────────────────

    /** Media de X en el conjunto de entrenamiento */
    @JsonProperty("meanX")
    private double meanX;

    /** Media de Y en el conjunto de entrenamiento */
    @JsonProperty("meanY")
    private double meanY;

    // ─── Métodos de Negocio ───────────────────────────────────────────────────

    /**
     * Realiza una predicción dada una variable independiente X.
     *
     * Aplica la ecuación: ŷ = slope * x + intercept
     *
     * @param x el valor de entrada para predecir
     * @return el valor Y predicho
     * @throws IllegalStateException si el modelo no ha sido entrenado
     */
    public double predict(double x) {
        if (!trained) {
            throw new IllegalStateException(
                "El modelo no ha sido entrenado. Use /api/model/train primero."
            );
        }
        return (slope * x) + intercept;
    }

    /**
     * Marca el modelo como recién entrenado y registra el timestamp.
     */
    public void markAsTrained() {
        this.trained = true;
        this.trainedAt = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * Interpreta la calidad del modelo basándose en R².
     *
     * @return descripción textual de la calidad del ajuste
     */
    public String getModelQuality() {
        if (!trained) return "Modelo no entrenado";
        if (rSquared >= 0.9)  return "Excelente (R²≥0.90)";
        if (rSquared >= 0.7)  return "Bueno (R²≥0.70)";
        if (rSquared >= 0.5)  return "Aceptable (R²≥0.50)";
        if (rSquared >= 0.3)  return "Débil (R²≥0.30)";
        return "Muy pobre (R²<0.30) - Datos posiblemente no lineales";
    }

    /**
     * Retorna la ecuación del modelo en formato legible.
     * Ejemplo: "ŷ = 2.5x + 3.1"
     *
     * @return String con la ecuación de la recta
     */
    public String getEquation() {
        if (!trained) return "Modelo no entrenado";
        String sign = intercept >= 0 ? " + " : " - ";
        return String.format("ŷ = %.4fx%s%.4f", slope, sign, Math.abs(intercept));
    }

    /**
     * Resumen completo del estado del modelo para logs y consola.
     */
    @Override
    public String toString() {
        if (!trained) return "LinearRegressionModel [NO ENTRENADO]";
        return String.format(
            "LinearRegressionModel{\n" +
            "  Ecuación   : %s\n" +
            "  R²         : %.4f (%s)\n" +
            "  MSE        : %.4f\n" +
            "  MAE        : %.4f\n" +
            "  Datos usados: %d\n" +
            "  Entrenado  : %s\n" +
            "}",
            getEquation(), rSquared, getModelQuality(),
            mse, mae, trainingDataSize, trainedAt
        );
    }
}
