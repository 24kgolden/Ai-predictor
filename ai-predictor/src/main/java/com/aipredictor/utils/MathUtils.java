package com.aipredictor.utils;

import com.aipredictor.model.DataPoint;

import java.util.List;

/**
 * ============================================================
 * UTILIDADES: MathUtils
 * ============================================================
 *
 * Clase de utilidades matemáticas y estadísticas.
 * Todos los métodos son estáticos ya que no requieren estado.
 *
 * Incluye:
 *  - Estadísticas básicas (media, varianza, desviación estándar)
 *  - Normalización de datos (Min-Max Scaling)
 *  - Correlación de Pearson
 *  - Formateo de números para presentación
 *
 * Principio de Responsabilidad Única:
 *  Solo contiene lógica matemática/estadística pura.
 * ============================================================
 */
public final class MathUtils {

    /** Constructor privado: clase utilitaria, no instanciable */
    private MathUtils() {
        throw new UnsupportedOperationException("Clase utilitaria, no instanciar.");
    }

    // ─── ESTADÍSTICAS BÁSICAS ─────────────────────────────────────────────────

    /**
     * Calcula la media aritmética de un arreglo de valores.
     *
     * @param values arreglo de doubles
     * @return media aritmética, o 0.0 si el arreglo está vacío
     */
    public static double mean(double[] values) {
        if (values == null || values.length == 0) return 0.0;
        double sum = 0.0;
        for (double v : values) sum += v;
        return sum / values.length;
    }

    /**
     * Calcula la varianza de un arreglo de valores.
     * Varianza = E[(X - μ)²]
     *
     * @param values arreglo de doubles
     * @return varianza, o 0.0 si el arreglo tiene menos de 2 elementos
     */
    public static double variance(double[] values) {
        if (values == null || values.length < 2) return 0.0;
        double mu = mean(values);
        double sum = 0.0;
        for (double v : values) {
            double diff = v - mu;
            sum += diff * diff;
        }
        return sum / values.length;
    }

    /**
     * Calcula la desviación estándar (raíz de la varianza).
     *
     * @param values arreglo de doubles
     * @return desviación estándar
     */
    public static double standardDeviation(double[] values) {
        return Math.sqrt(variance(values));
    }

    /**
     * Encuentra el valor mínimo de un arreglo.
     *
     * @param values arreglo de doubles
     * @return el valor mínimo
     * @throws IllegalArgumentException si el arreglo está vacío
     */
    public static double min(double[] values) {
        if (values == null || values.length == 0)
            throw new IllegalArgumentException("Arreglo vacío");
        double min = values[0];
        for (double v : values) if (v < min) min = v;
        return min;
    }

    /**
     * Encuentra el valor máximo de un arreglo.
     *
     * @param values arreglo de doubles
     * @return el valor máximo
     * @throws IllegalArgumentException si el arreglo está vacío
     */
    public static double max(double[] values) {
        if (values == null || values.length == 0)
            throw new IllegalArgumentException("Arreglo vacío");
        double max = values[0];
        for (double v : values) if (v > max) max = v;
        return max;
    }

    // ─── CORRELACIÓN ─────────────────────────────────────────────────────────

    /**
     * Calcula el coeficiente de correlación de Pearson entre X e Y.
     *
     * r = Σ[(xi - x̄)(yi - ȳ)] / sqrt[Σ(xi-x̄)² * Σ(yi-ȳ)²]
     *
     * Rango: -1.0 (correlación negativa perfecta) a 1.0 (positiva perfecta)
     * Cerca de 0 indica poca o ninguna correlación lineal.
     *
     * @param dataPoints lista de DataPoints
     * @return coeficiente de correlación de Pearson
     */
    public static double pearsonCorrelation(List<DataPoint> dataPoints) {
        if (dataPoints == null || dataPoints.size() < 2) return 0.0;

        List<DataPoint> labeled = dataPoints.stream()
            .filter(DataPoint::isLabeled).toList();

        int n = labeled.size();
        if (n < 2) return 0.0;

        double[] xs = labeled.stream().mapToDouble(DataPoint::getX).toArray();
        double[] ys = labeled.stream().mapToDouble(p -> p.getY()).toArray();

        double meanX = mean(xs);
        double meanY = mean(ys);

        double numerator = 0.0, sumXX = 0.0, sumYY = 0.0;

        for (int i = 0; i < n; i++) {
            double dx = xs[i] - meanX;
            double dy = ys[i] - meanY;
            numerator += dx * dy;
            sumXX     += dx * dx;
            sumYY     += dy * dy;
        }

        double denominator = Math.sqrt(sumXX * sumYY);
        return (denominator < 1e-10) ? 0.0 : (numerator / denominator);
    }

    /**
     * Interpreta el coeficiente de correlación de Pearson.
     *
     * @param r coeficiente de Pearson
     * @return interpretación textual
     */
    public static String interpretCorrelation(double r) {
        double abs = Math.abs(r);
        String direction = r >= 0 ? "positiva" : "negativa";
        if (abs >= 0.9) return "Correlación " + direction + " muy fuerte (" + String.format("%.3f", r) + ")";
        if (abs >= 0.7) return "Correlación " + direction + " fuerte (" + String.format("%.3f", r) + ")";
        if (abs >= 0.5) return "Correlación " + direction + " moderada (" + String.format("%.3f", r) + ")";
        if (abs >= 0.3) return "Correlación " + direction + " débil (" + String.format("%.3f", r) + ")";
        return "Sin correlación lineal significativa (" + String.format("%.3f", r) + ")";
    }

    // ─── NORMALIZACIÓN ────────────────────────────────────────────────────────

    /**
     * Aplica normalización Min-Max a un arreglo de valores.
     * Escala todos los valores al rango [0, 1].
     *
     * Formula: x_norm = (x - min) / (max - min)
     *
     * @param values arreglo original
     * @return nuevo arreglo normalizado en [0, 1]
     */
    public static double[] minMaxNormalize(double[] values) {
        if (values == null || values.length == 0) return new double[0];

        double minVal = min(values);
        double maxVal = max(values);
        double range  = maxVal - minVal;

        if (Math.abs(range) < 1e-10) {
            // Todos los valores son iguales → devuelve ceros
            return new double[values.length];
        }

        double[] normalized = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            normalized[i] = (values[i] - minVal) / range;
        }
        return normalized;
    }

    // ─── FORMATEO ─────────────────────────────────────────────────────────────

    /**
     * Formatea un número double con n decimales.
     *
     * @param value    número a formatear
     * @param decimals cantidad de decimales
     * @return String formateado
     */
    public static String format(double value, int decimals) {
        return String.format("%." + decimals + "f", value);
    }

    /**
     * Genera una barra de progreso ASCII proporcional a un valor.
     * Útil para mostrar métricas en consola.
     *
     * Ejemplo para R²=0.85, maxWidth=20: "█████████████████░░░"
     *
     * @param value    valor entre 0.0 y 1.0
     * @param maxWidth ancho total de la barra
     * @return String con la barra ASCII
     */
    public static String progressBar(double value, int maxWidth) {
        int filled = (int) Math.round(value * maxWidth);
        filled = Math.max(0, Math.min(maxWidth, filled));
        return "█".repeat(filled) + "░".repeat(maxWidth - filled);
    }
}
