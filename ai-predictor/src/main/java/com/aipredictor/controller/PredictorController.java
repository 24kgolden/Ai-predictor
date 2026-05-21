package com.aipredictor.controller;

import com.aipredictor.model.DataPoint;
import com.aipredictor.model.LinearRegressionModel;
import com.aipredictor.model.PredictionResult;
import com.aipredictor.model.TrainingRequest;
import com.aipredictor.service.ModelOrchestrator;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * ============================================================
 * CONTROLADOR REST: PredictorController
 * ============================================================
 *
 * Expone la API REST del sistema de predicción de IA.
 * Todos los endpoints están bajo el prefijo /api
 *
 * ENDPOINTS DISPONIBLES:
 * ┌─────────────────────────────────────────────────────────┐
 * │ GET  /api/model/status          → Estado del modelo     │
 * │ GET  /api/data                  → Ver datos guardados   │
 * │ POST /api/model/train           → Entrenar el modelo    │
 * │ POST /api/model/train/add       → Agregar dato + reent. │
 * │ POST /api/predict               → Predicción simple     │
 * │ POST /api/predict/batch         → Predicción en lote    │
 * │ DELETE /api/model/reset         → Reiniciar modelo      │
 * └─────────────────────────────────────────────────────────┘
 *
 * Principio abierto/cerrado (O de SOLID):
 *  Nuevos endpoints pueden agregarse sin modificar los existentes.
 * ============================================================
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")  // Permite peticiones desde cualquier origen (CORS)
public class PredictorController {

    private static final Logger log = LoggerFactory.getLogger(PredictorController.class);

    /** Servicio orquestador que coordina entrenamiento y predicción */
    private final ModelOrchestrator orchestrator;

    @Autowired
    public PredictorController(ModelOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    // ─── GET /api/model/status ────────────────────────────────────────────────

    /**
     * Devuelve el estado actual del modelo entrenado.
     *
     * Ejemplo de respuesta:
     * {
     *   "trained": true,
     *   "equation": "ŷ = 2.5x + 0.3",
     *   "rSquared": 0.982,
     *   "modelQuality": "Excelente",
     *   ...
     * }
     *
     * @return 200 OK con el estado del modelo
     */
    @GetMapping("/model/status")
    public ResponseEntity<LinearRegressionModel> getModelStatus() {
        log.info("GET /api/model/status");
        LinearRegressionModel model = orchestrator.getCurrentModel();
        return ResponseEntity.ok(model);
    }

    // ─── GET /api/data ────────────────────────────────────────────────────────

    /**
     * Devuelve todos los puntos de datos almacenados en el CSV.
     *
     * @return 200 OK con lista de DataPoints
     */
    @GetMapping("/data")
    public ResponseEntity<Map<String, Object>> getData() {
        log.info("GET /api/data");
        List<DataPoint> data = orchestrator.loadStoredData();
        return ResponseEntity.ok(Map.of(
            "count", data.size(),
            "dataPoints", data,
            "dataDirectory", orchestrator.getDataDirectory()
        ));
    }

    // ─── POST /api/model/train ────────────────────────────────────────────────

    /**
     * Entrena el modelo con los puntos de datos proporcionados.
     *
     * Body esperado:
     * {
     *   "dataPoints": [
     *     { "x": 1.0, "y": 2.5 },
     *     { "x": 2.0, "y": 4.8 },
     *     { "x": 3.0, "y": 7.1 }
     *   ]
     * }
     *
     * @param request cuerpo de la solicitud con los datos
     * @return 200 OK con el modelo entrenado, o 400/500 si hay error
     */
    @PostMapping("/model/train")
    public ResponseEntity<?> trainModel(@Valid @RequestBody TrainingRequest request) {
        log.info("POST /api/model/train - {} puntos", request.getDataPoints().size());
        try {
            LinearRegressionModel model = orchestrator.trainAndSave(request.getDataPoints());
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Modelo entrenado exitosamente",
                "model", model
            ));
        } catch (IllegalArgumentException e) {
            log.warn("Datos inválidos para entrenamiento: {}", e.getMessage());
            return ResponseEntity.badRequest().body(
                errorResponse(e.getMessage(), HttpStatus.BAD_REQUEST)
            );
        } catch (IOException e) {
            log.error("Error al persistir modelo: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                errorResponse("Error al guardar datos: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR)
            );
        }
    }

    // ─── POST /api/model/train/add ────────────────────────────────────────────

    /**
     * Agrega un nuevo punto de datos y re-entrena el modelo.
     * Útil para aprendizaje incremental.
     *
     * Body esperado:
     * { "x": 4.0, "y": 9.5, "label": "punto nuevo" }
     *
     * @param point nuevo punto de datos
     * @return 200 OK con el modelo re-entrenado
     */
    @PostMapping("/model/train/add")
    public ResponseEntity<?> addDataPointAndRetrain(@RequestBody DataPoint point) {
        log.info("POST /api/model/train/add - nuevo punto: {}", point);

        if (point.getY() == null) {
            return ResponseEntity.badRequest().body(
                errorResponse("El valor Y es obligatorio para entrenamiento",
                    HttpStatus.BAD_REQUEST)
            );
        }

        try {
            LinearRegressionModel model = orchestrator.addDataPointAndRetrain(point);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Punto agregado y modelo re-entrenado",
                "model", model
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                errorResponse(e.getMessage(), HttpStatus.BAD_REQUEST)
            );
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                errorResponse(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR)
            );
        }
    }

    // ─── POST /api/predict ────────────────────────────────────────────────────

    /**
     * Realiza una predicción para un valor X dado.
     *
     * Body esperado:
     * { "x": 5.0 }
     *
     * Respuesta:
     * {
     *   "inputX": 5.0,
     *   "predictedY": 12.8,
     *   "confidenceLow": 11.2,
     *   "confidenceHigh": 14.4,
     *   "equation": "ŷ = 2.5x + 0.3",
     *   "modelRSquared": 0.982
     * }
     *
     * @param body mapa con clave "x"
     * @return 200 OK con PredictionResult
     */
    @PostMapping("/predict")
    public ResponseEntity<?> predict(@RequestBody Map<String, Double> body) {
        Double x = body.get("x");
        if (x == null) {
            return ResponseEntity.badRequest().body(
                errorResponse("El campo 'x' es obligatorio", HttpStatus.BAD_REQUEST)
            );
        }

        log.info("POST /api/predict - x={}", x);

        try {
            PredictionResult result = orchestrator.predict(x);
            return ResponseEntity.ok(result);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                errorResponse(e.getMessage(), HttpStatus.CONFLICT)
            );
        }
    }

    // ─── POST /api/predict/batch ──────────────────────────────────────────────

    /**
     * Realiza predicciones en lote para múltiples valores X.
     *
     * Body esperado:
     * { "values": [1.0, 2.0, 3.0, 4.0, 5.0] }
     *
     * @param body mapa con clave "values"
     * @return 200 OK con lista de PredictionResult
     */
    @PostMapping("/predict/batch")
    public ResponseEntity<?> predictBatch(
            @RequestBody Map<String, @NotEmpty List<Double>> body) {

        List<Double> values = body.get("values");
        if (values == null || values.isEmpty()) {
            return ResponseEntity.badRequest().body(
                errorResponse("El campo 'values' es obligatorio y no puede estar vacío",
                    HttpStatus.BAD_REQUEST)
            );
        }

        log.info("POST /api/predict/batch - {} valores", values.size());

        try {
            List<PredictionResult> results = orchestrator.predictBatch(values);
            return ResponseEntity.ok(Map.of(
                "count", results.size(),
                "predictions", results
            ));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                errorResponse(e.getMessage(), HttpStatus.CONFLICT)
            );
        }
    }

    // ─── DELETE /api/model/reset ──────────────────────────────────────────────

    /**
     * Reinicia el modelo en memoria (no borra los archivos CSV/JSON).
     *
     * @return 200 OK con mensaje de confirmación
     */
    @DeleteMapping("/model/reset")
    public ResponseEntity<Map<String, String>> resetModel() {
        log.info("DELETE /api/model/reset");
        orchestrator.resetModel();
        return ResponseEntity.ok(Map.of(
            "success", "true",
            "message", "Modelo reiniciado exitosamente"
        ));
    }

    // ─── MANEJO GLOBAL DE ERRORES ─────────────────────────────────────────────

    /**
     * Construye un mapa de error estándar para las respuestas de error.
     *
     * @param message  mensaje descriptivo del error
     * @param status   código HTTP del error
     * @return mapa con estructura: { error, message, status }
     */
    private Map<String, Object> errorResponse(String message, HttpStatus status) {
        return Map.of(
            "error", status.getReasonPhrase(),
            "message", message,
            "status", status.value()
        );
    }
}
