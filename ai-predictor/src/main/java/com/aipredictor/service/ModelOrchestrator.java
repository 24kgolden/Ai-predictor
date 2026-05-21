package com.aipredictor.service;

import com.aipredictor.model.DataPoint;
import com.aipredictor.model.LinearRegressionModel;
import com.aipredictor.model.PredictionResult;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

/**
 * ============================================================
 * SERVICIO: ModelOrchestrator
 * ============================================================
 *
 * Orquesta las operaciones de alto nivel entre los servicios:
 *  - LinearRegressionService (lógica de IA)
 *  - PersistenceService      (lectura/escritura de archivos)
 *
 * Es el punto de entrada principal para los controladores REST
 * y la vista de consola. Aplica el patrón Facade: simplifica
 * la interacción con múltiples subsistemas.
 *
 * Responsabilidades:
 *  1. Coordinar entrenamiento + persistencia automática
 *  2. Cargar modelo previo al iniciar la app (@PostConstruct)
 *  3. Gestionar el dataset en memoria + CSV
 *  4. Exponer operaciones simples para controladores y consola
 *
 * Patrón: Facade + Orchestrator
 * ============================================================
 */
@Service
public class ModelOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(ModelOrchestrator.class);

    /** Servicio de algoritmo de regresión lineal */
    private final LinearRegressionService regressionService;

    /** Servicio de persistencia CSV/JSON */
    private final PersistenceService persistenceService;

    /**
     * Inyección de dependencias vía constructor (mejor práctica sobre @Autowired en campo).
     */
    @Autowired
    public ModelOrchestrator(LinearRegressionService regressionService,
                             PersistenceService persistenceService) {
        this.regressionService = regressionService;
        this.persistenceService = persistenceService;
    }

    // ─── INICIALIZACIÓN ───────────────────────────────────────────────────────

    /**
     * Se ejecuta automáticamente después de la construcción del bean Spring.
     * Intenta cargar el modelo y los datos previos desde los archivos.
     */
    @PostConstruct
    public void initialize() {
        log.info("Inicializando ModelOrchestrator...");

        // 1. Intentar cargar modelo previo desde JSON
        try {
            LinearRegressionModel savedModel = persistenceService.loadModelJSON();
            if (savedModel != null && savedModel.isTrained()) {
                regressionService.loadModel(savedModel);
                log.info("✓ Modelo previo cargado: {}", savedModel.getEquation());
            }
        } catch (IOException e) {
            log.warn("No se pudo cargar el modelo previo: {}", e.getMessage());
        }

        log.info("ModelOrchestrator listo. Directorio de datos: {}",
            persistenceService.getDataDirectoryPath());
    }

    // ─── ENTRENAMIENTO ────────────────────────────────────────────────────────

    /**
     * Entrena el modelo con los datos proporcionados y persiste
     * automáticamente tanto los datos como el modelo resultante.
     *
     * Flujo:
     *  1. Entrenar con LinearRegressionService
     *  2. Guardar datos en CSV
     *  3. Guardar modelo en JSON
     *
     * @param dataPoints puntos de entrenamiento
     * @return modelo entrenado con métricas
     * @throws IllegalArgumentException si los datos son inválidos
     * @throws IOException              si falla la persistencia
     */
    public LinearRegressionModel trainAndSave(List<DataPoint> dataPoints)
            throws IOException {

        log.info("Iniciando entrenamiento con {} puntos", dataPoints.size());

        // Paso 1: Entrenar el modelo
        LinearRegressionModel model = regressionService.train(dataPoints);

        // Paso 2: Persistir los datos de entrenamiento en CSV
        try {
            persistenceService.saveDataPointsCSV(dataPoints);
            log.info("Datos guardados en CSV.");
        } catch (IOException e) {
            log.error("Error al guardar CSV: {}", e.getMessage());
            throw e;
        }

        // Paso 3: Persistir el modelo entrenado en JSON
        try {
            persistenceService.saveModelJSON(model);
            log.info("Modelo guardado en JSON.");
        } catch (IOException e) {
            log.error("Error al guardar modelo JSON: {}", e.getMessage());
            throw e;
        }

        return model;
    }

    /**
     * Agrega un nuevo punto de datos, lo guarda en CSV y re-entrena
     * el modelo con todos los datos históricos + el nuevo.
     *
     * Útil para aprendizaje incremental.
     *
     * @param newPoint nuevo punto de datos
     * @return modelo re-entrenado
     * @throws IOException si falla la persistencia
     */
    public LinearRegressionModel addDataPointAndRetrain(DataPoint newPoint)
            throws IOException {

        // 1. Cargar datos históricos del CSV
        List<DataPoint> existingData;
        try {
            existingData = persistenceService.loadDataPointsCSV();
        } catch (Exception e) {
            existingData = new java.util.ArrayList<>();
        }

        // 2. Agregar el nuevo punto
        existingData.add(newPoint);
        log.info("Nuevo punto agregado. Total de datos: {}", existingData.size());

        // 3. Re-entrenar con todos los datos
        return trainAndSave(existingData);
    }

    // ─── PREDICCIÓN ───────────────────────────────────────────────────────────

    /**
     * Realiza una predicción para el valor X dado.
     *
     * @param x valor de entrada
     * @return resultado de predicción con intervalo de confianza
     */
    public PredictionResult predict(double x) {
        return regressionService.predict(x);
    }

    /**
     * Realiza predicciones en lote para una lista de valores X.
     *
     * @param xValues lista de valores X
     * @return lista de resultados de predicción
     */
    public List<PredictionResult> predictBatch(List<Double> xValues) {
        return regressionService.predictBatch(xValues);
    }

    // ─── ESTADO Y DATOS ───────────────────────────────────────────────────────

    /**
     * Obtiene el modelo actual en memoria.
     *
     * @return modelo actual (puede no estar entrenado)
     */
    public LinearRegressionModel getCurrentModel() {
        return regressionService.getCurrentModel();
    }

    /**
     * Carga los datos del CSV para mostrarlos al usuario.
     *
     * @return lista de DataPoints del archivo CSV, vacía si no existe
     */
    public List<DataPoint> loadStoredData() {
        try {
            return persistenceService.loadDataPointsCSV();
        } catch (Exception e) {
            log.error("Error al cargar datos del CSV: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Reinicia completamente el modelo (no borra los archivos).
     */
    public void resetModel() {
        regressionService.resetModel();
        log.info("Modelo reiniciado en memoria.");
    }

    /**
     * Informa si hay un modelo entrenado disponible.
     *
     * @return true si el modelo está listo para predecir
     */
    public boolean isModelTrained() {
        return regressionService.getCurrentModel().isTrained();
    }

    /**
     * Retorna la ruta del directorio de datos.
     *
     * @return path absoluto como String
     */
    public String getDataDirectory() {
        return persistenceService.getDataDirectoryPath();
    }
}
