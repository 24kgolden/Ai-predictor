package com.aipredictor.service;

import com.aipredictor.model.DataPoint;
import com.aipredictor.model.LinearRegressionModel;
import com.aipredictor.model.PredictionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ============================================================
 * TESTS: LinearRegressionServiceTest
 * ============================================================
 *
 * Pruebas unitarias para el algoritmo de Regresión Lineal.
 * Verifica:
 *  - Entrenamiento correcto con datos lineales perfectos
 *  - Cálculo preciso de slope e intercept
 *  - Métricas R², MSE, MAE
 *  - Predicciones correctas
 *  - Manejo de errores (pocos datos, X constante, etc.)
 * ============================================================
 */
@DisplayName("Tests del Servicio de Regresión Lineal")
class LinearRegressionServiceTest {

    private LinearRegressionService service;

    /** Datos lineales perfectos: y = 2x + 1 */
    private static final List<DataPoint> PERFECT_LINEAR_DATA = List.of(
        new DataPoint(1.0, 3.0),   // y = 2(1) + 1 = 3
        new DataPoint(2.0, 5.0),   // y = 2(2) + 1 = 5
        new DataPoint(3.0, 7.0),   // y = 2(3) + 1 = 7
        new DataPoint(4.0, 9.0),   // y = 2(4) + 1 = 9
        new DataPoint(5.0, 11.0)   // y = 2(5) + 1 = 11
    );

    @BeforeEach
    void setUp() {
        service = new LinearRegressionService();
    }

    // ─── TESTS DE ENTRENAMIENTO ───────────────────────────────────────────────

    @Test
    @DisplayName("Entrenamiento con datos lineales perfectos → slope=2, intercept=1")
    void trainWithPerfectLinearData_shouldComputeCorrectParameters() {
        LinearRegressionModel model = service.train(PERFECT_LINEAR_DATA);

        assertAll("Parámetros del modelo deben ser precisos",
            () -> assertEquals(2.0, model.getSlope(),     0.001, "Slope debe ser ~2.0"),
            () -> assertEquals(1.0, model.getIntercept(), 0.001, "Intercept debe ser ~1.0"),
            () -> assertEquals(1.0, model.getRSquared(),  0.001, "R² debe ser 1.0 (perfecto)"),
            () -> assertEquals(0.0, model.getMse(),       0.001, "MSE debe ser ~0 (sin error)"),
            () -> assertTrue(model.isTrained(),                  "Modelo debe estar marcado como entrenado")
        );
    }

    @Test
    @DisplayName("El modelo debe estar no-entrenado al inicio")
    void freshService_modelShouldNotBeTrained() {
        assertFalse(service.getCurrentModel().isTrained(),
            "Modelo nuevo no debe estar entrenado");
    }

    @Test
    @DisplayName("Entrenamiento guarda timestamp")
    void trainShouldSetTrainedAt() {
        LinearRegressionModel model = service.train(PERFECT_LINEAR_DATA);
        assertNotNull(model.getTrainedAt(), "Debe tener timestamp de entrenamiento");
    }

    // ─── TESTS DE PREDICCIÓN ──────────────────────────────────────────────────

    @Test
    @DisplayName("Predecir x=6 con modelo y=2x+1 → resultado debe ser ~13")
    void predictAfterTraining_shouldReturnCorrectValue() {
        service.train(PERFECT_LINEAR_DATA);
        PredictionResult result = service.predict(6.0);

        assertEquals(13.0, result.getPredictedY(), 0.01,
            "Predicción para x=6 debe ser ~13.0");
        assertEquals(6.0, result.getInputX(), 0.001,
            "Input X debe ser el mismo que se pasó");
    }

    @Test
    @DisplayName("Predicción sin entrenar debe lanzar IllegalStateException")
    void predictWithoutTraining_shouldThrowIllegalStateException() {
        assertThrows(IllegalStateException.class,
            () -> service.predict(5.0),
            "Predecir sin entrenar debe lanzar IllegalStateException"
        );
    }

    @Test
    @DisplayName("PredictionResult debe incluir intervalo de confianza")
    void predictResult_shouldHaveConfidenceInterval() {
        service.train(PERFECT_LINEAR_DATA);
        PredictionResult result = service.predict(3.0);

        assertAll("Intervalo de confianza",
            () -> assertTrue(result.getConfidenceLow()  <= result.getPredictedY()),
            () -> assertTrue(result.getConfidenceHigh() >= result.getPredictedY())
        );
    }

    // ─── TESTS DE MANEJO DE ERRORES ───────────────────────────────────────────

    @Test
    @DisplayName("Entrenar con lista vacía debe lanzar excepción")
    void trainWithEmptyList_shouldThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> service.train(List.of()),
            "Lista vacía debe lanzar excepción"
        );
    }

    @Test
    @DisplayName("Entrenar con solo 1 punto debe lanzar excepción")
    void trainWithOnePoint_shouldThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> service.train(List.of(new DataPoint(1.0, 2.0))),
            "Un solo punto debe lanzar excepción"
        );
    }

    @Test
    @DisplayName("Entrenar con todos los X iguales debe lanzar excepción")
    void trainWithConstantX_shouldThrowException() {
        List<DataPoint> constantX = List.of(
            new DataPoint(5.0, 1.0),
            new DataPoint(5.0, 2.0),
            new DataPoint(5.0, 3.0)
        );
        assertThrows(IllegalArgumentException.class,
            () -> service.train(constantX),
            "X constante debe lanzar excepción"
        );
    }

    // ─── TESTS DE RESET ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Reset debe borrar el modelo entrenado")
    void resetModel_shouldClearTrainedState() {
        service.train(PERFECT_LINEAR_DATA);
        assertTrue(service.getCurrentModel().isTrained());

        service.resetModel();
        assertFalse(service.getCurrentModel().isTrained(),
            "Después de reset, el modelo no debe estar entrenado");
    }
}
