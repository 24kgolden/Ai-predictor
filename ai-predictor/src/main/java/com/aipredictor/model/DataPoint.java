package com.aipredictor.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ============================================================
 * MODELO: DataPoint
 * ============================================================
 *
 * Representa un punto de datos en el sistema de predicción.
 * Cada DataPoint contiene:
 *  - Una variable independiente X (entrada/característica)
 *  - Una variable dependiente Y (salida/etiqueta) - puede ser
 *    nula si es un punto de predicción (aún no tiene respuesta)
 *  - Una etiqueta descriptiva opcional
 *
 * Ejemplo de uso:
 *  - X = horas estudiadas, Y = calificación obtenida
 *  - X = metros cuadrados, Y = precio de la casa
 *  - X = temperatura, Y = ventas de helados
 *
 * Patrón: Value Object (inmutable conceptualmente, aunque Lombok
 * genera setters por flexibilidad con Jackson/OpenCSV)
 * ============================================================
 */
@Data                   // Lombok: genera getters, setters, equals, hashCode, toString
@Builder                // Lombok: patrón Builder para construcción fluida
@NoArgsConstructor      // Lombok: constructor vacío requerido por Jackson/OpenCSV
@AllArgsConstructor     // Lombok: constructor con todos los campos
public class DataPoint {

    /**
     * Variable independiente (característica/feature).
     * Ejemplo: horas de estudio, temperatura, tamaño en m².
     */
    @JsonProperty("x")
    private double x;

    /**
     * Variable dependiente (etiqueta/label).
     * Puede ser null para puntos de predicción donde Y es desconocida.
     * Ejemplo: calificación, ventas, precio.
     */
    @JsonProperty("y")
    private Double y;

    /**
     * Etiqueta descriptiva opcional para identificar el punto.
     * Ejemplo: "Semana 1", "Casa centro", "Enero 2024".
     */
    @JsonProperty("label")
    private String label;

    /**
     * Constructor conveniente para puntos de entrenamiento (con X e Y conocidas).
     *
     * @param x variable independiente
     * @param y variable dependiente
     */
    public DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
        this.label = "";
    }

    /**
     * Constructor para puntos de predicción (solo X conocida).
     *
     * @param x variable independiente
     */
    public DataPoint(double x) {
        this.x = x;
        this.y = null;
        this.label = "";
    }

    /**
     * Verifica si este punto tiene etiqueta Y definida
     * (es un punto de entrenamiento, no de predicción).
     *
     * @return true si Y no es null
     */
    public boolean isLabeled() {
        return this.y != null;
    }

    /**
     * Representación legible del punto de datos.
     */
    @Override
    public String toString() {
        String yStr = (y != null) ? String.format("%.4f", y) : "?";
        String lbl  = (label != null && !label.isEmpty()) ? " [" + label + "]" : "";
        return String.format("DataPoint(x=%.4f, y=%s%s)", x, yStr, lbl);
    }
}
