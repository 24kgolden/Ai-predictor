package com.aipredictor.service;

import com.aipredictor.model.DataPoint;
import com.aipredictor.model.LinearRegressionModel;
import com.aipredictor.model.PredictionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * ============================================================
 * SERVICIO: LinearRegressionService
 * ============================================================
 *
 * Implementa el algoritmo de Regresión Lineal Simple desde cero
 * usando Mínimos Cuadrados Ordinarios (OLS - Ordinary Least Squares).
 *
 * MATEMÁTICAS DETRÁS DEL ALGORITMO:
 *
 * Dado un dataset de n puntos (x₁,y₁), (x₂,y₂), ..., (xₙ,yₙ),
 * buscamos la recta ŷ = mx + b que minimiza la suma de errores
 * al cuadrado: Σ(yi - ŷi)²
 *
 * Las fórmulas analíticas son:
 *
 *   slope (m) = [ Σ(xi*yi) - n*x̄*ȳ ] / [ Σ(xi²) - n*x̄² ]
 *             = Σ[(xi - x̄)(yi - ȳ)] / Σ[(xi - x̄)²]
 *
 *   intercept (b) = ȳ - m * x̄
 *
 *   R² = 1 - SS_res/SS_tot
 *      donde SS_res = Σ(yi - ŷi)²   (errores del modelo)
 *            SS_tot = Σ(yi - ȳ)²    (variación total)
 *
 * Principios SOLID aplicados:
 *  - S: Solo responsabilidad de entrenamiento y predicción
 *  - O: Abierto para extender (ej: regresión múltiple)
 *  - D: Depende de abstracciones (modelos, no implementaciones)
 * ============================================================
 */
@Service  // Spring Bean: singleton gestionado por el contenedor IoC
public class LinearRegressionService {

    private static final Logger log = LoggerFactory.getLogger(LinearRegressionService.class);

    /** Número mínimo de puntos necesarios para entrenar */
    private static final int MIN_TRAINING_POINTS = 2;

    // ─── Estado del Modelo ────────────────────────────────────────────────────

    /**
     * Modelo actual en memoria.
     * Nota: En producción real se usaría una base de datos o repositorio.
     * Aquí es un campo de instancia del Service (singleton en Spring).
     */
    private LinearRegressionModel currentModel = new LinearRegressionModel();

    // ─── ENTRENAMIENTO ────────────────────────────────────────────────────────

    /**
     * Entrena el modelo de Regresión Lineal con los datos proporcionados.
     *
     * Proceso:
     *  1. Validar datos de entrada
     *  2. Calcular medias de X e Y
     *  3. Calcular slope (pendiente) con la fórmula OLS
     *  4. Calcular intercept (intersección)
     *  5. Calcular métricas de evaluación (R², MSE, MAE)
     *  6. Actualizar el modelo en memoria
     *
     * @param dataPoints lista de puntos de entrenamiento (x, y)
     * @return el modelo entrenado con sus métricas
     * @throws IllegalArgumentException si los datos son inválidos
     */
    public LinearRegressionModel train(List<DataPoint> dataPoints) {
        log.info("Iniciando entrenamiento con {} puntos de datos", dataPoints.size());

        // ── Paso 1: Validación ────────────────────────────────────────────────
        validateTrainingData(dataPoints);

        // Filtrar solo puntos etiquetados (con Y definida)
        List<DataPoint> labeled = dataPoints.stream()
            .filter(DataPoint::isLabeled)
            .toList();

        if (labeled.size() < MIN_TRAINING_POINTS) {
            throw new IllegalArgumentException(
                "Se necesitan al menos " + MIN_TRAINING_POINTS +
                " puntos con valor Y definido. Solo hay: " + labeled.size()
            );
        }

        int n = labeled.size();

        // ── Paso 2: Calcular medias ───────────────────────────────────────────
        double meanX = labeled.stream().mapToDouble(DataPoint::getX).average().orElse(0.0);
        double meanY = labeled.stream().mapToDouble(p -> p.getY()).average().orElse(0.0);
        log.debug("Medias calculadas: x̄={}, ȳ={}", meanX, meanY);

        // ── Paso 3: Calcular Slope (pendiente) ───────────────────────────────
        // numerator   = Σ[(xi - x̄)(yi - ȳ)]
        // denominator = Σ[(xi - x̄)²]
        double numerator   = 0.0;
        double denominator = 0.0;

        for (DataPoint p : labeled) {
            double xDiff = p.getX() - meanX;
            double yDiff = p.getY() - meanY;
            numerator   += xDiff * yDiff;
            denominator += xDiff * xDiff;
        }

        // Evitar división por cero (todos los X son iguales → línea vertical)
        if (Math.abs(denominator) < 1e-10) {
            throw new IllegalArgumentException(
                "Todos los valores de X son idénticos. " +
                "La regresión lineal requiere variación en X."
            );
        }

        double slope     = numerator / denominator;
        double intercept = meanY - (slope * meanX);
        log.debug("Parámetros: slope={}, intercept={}", slope, intercept);

        // ── Paso 4: Calcular métricas de evaluación ───────────────────────────
        double ssTot = 0.0;  // Variación total: Σ(yi - ȳ)²
        double ssRes = 0.0;  // Errores residuales: Σ(yi - ŷi)²
        double sumAbsErr = 0.0; // Para MAE

        for (DataPoint p : labeled) {
            double predicted = slope * p.getX() + intercept;
            double residual  = p.getY() - predicted;
            ssRes     += residual * residual;
            ssTot     += (p.getY() - meanY) * (p.getY() - meanY);
            sumAbsErr += Math.abs(residual);
        }

        // R² = 1 - SS_residual / SS_total
        double rSquared = (ssTot < 1e-10) ? 1.0 : (1.0 - (ssRes / ssTot));

        // MSE = SS_residual / n
        double mse = ssRes / n;

        // MAE = Σ|residuales| / n
        double mae = sumAbsErr / n;

        log.debug("Métricas: R²={}, MSE={}, MAE={}", rSquared, mse, mae);

        // ── Paso 5: Construir y guardar el modelo ─────────────────────────────
        currentModel = LinearRegressionModel.builder()
            .slope(slope)
            .intercept(intercept)
            .rSquared(rSquared)
            .mse(mse)
            .mae(mae)
            .trainingDataSize(n)
            .meanX(meanX)
            .meanY(meanY)
            .build();

        currentModel.markAsTrained();

        log.info("Entrenamiento completado. {}", currentModel);
        return currentModel;
    }

    // ─── PREDICCIÓN ───────────────────────────────────────────────────────────

    /**
     * Realiza una predicción para un valor X dado.
     *
     * @param x valor de la variable independiente
     * @return PredictionResult con el valor predicho e intervalo de confianza
     * @throws IllegalStateException si el modelo no está entrenado
     */
    public PredictionResult predict(double x) {
        log.info("Prediciendo para x={}", x);

        if (!currentModel.isTrained()) {
            throw new IllegalStateException(
                "El modelo no está entrenado. Primero entrene con datos."
            );
        }

        PredictionResult result = PredictionResult.from(x, currentModel);
        log.debug("Predicción: {}", result);
        return result;
    }

    /**
     * Realiza predicciones para múltiples valores X.
     *
     * @param xValues lista de valores X
     * @return lista de PredictionResult
     */
    public List<PredictionResult> predictBatch(List<Double> xValues) {
        log.info("Predicción en lote para {} valores", xValues.size());
        return xValues.stream()
            .map(this::predict)
            .toList();
    }

    // ─── ACCESO AL MODELO ─────────────────────────────────────────────────────

    /**
     * Obtiene el modelo actualmente en memoria.
     *
     * @return el modelo actual (puede no estar entrenado)
     */
    public LinearRegressionModel getCurrentModel() {
        return currentModel;
    }

    /**
     * Carga un modelo pre-entrenado (desde persistencia) en memoria.
     * Usado por PersistenceService al arrancar la aplicación.
     *
     * @param model modelo previamente entrenado
     */
    public void loadModel(LinearRegressionModel model) {
        if (model != null && model.isTrained()) {
            this.currentModel = model;
            log.info("Modelo cargado desde persistencia: {}", model.getEquation());
        }
    }

    /**
     * Reinicia el modelo eliminando el entrenamiento actual.
     */
    public void resetModel() {
        this.currentModel = new LinearRegressionModel();
        log.info("Modelo reiniciado.");
    }

    // ─── VALIDACIONES PRIVADAS ────────────────────────────────────────────────

    /**
     * Valida la lista de datos de entrenamiento antes de usarla.
     *
     * @param dataPoints lista a validar
     * @throws IllegalArgumentException si la lista es nula, vacía o tiene datos inválidos
     */
    private void validateTrainingData(List<DataPoint> dataPoints) {
        if (dataPoints == null || dataPoints.isEmpty()) {
            throw new IllegalArgumentException("La lista de datos no puede ser nula o vacía.");
        }
        if (dataPoints.size() < MIN_TRAINING_POINTS) {
            throw new IllegalArgumentException(
                "Se necesitan al menos " + MIN_TRAINING_POINTS + " puntos de datos."
            );
        }

        // Verificar que no haya NaN o Infinity en los datos
        for (DataPoint p : dataPoints) {
            if (Double.isNaN(p.getX()) || Double.isInfinite(p.getX())) {
                throw new IllegalArgumentException("Valor X inválido (NaN o Infinity): " + p);
            }
            if (p.getY() != null && (Double.isNaN(p.getY()) || Double.isInfinite(p.getY()))) {
                throw new IllegalArgumentException("Valor Y inválido (NaN o Infinity): " + p);
            }
        }
    }
}
