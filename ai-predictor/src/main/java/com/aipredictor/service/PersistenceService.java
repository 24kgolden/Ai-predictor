package com.aipredictor.service;

import com.aipredictor.model.DataPoint;
import com.aipredictor.model.LinearRegressionModel;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * SERVICIO: PersistenceService
 * ============================================================
 *
 * Gestiona la persistencia de datos en dos formatos:
 *
 *  1. CSV  → Almacena los puntos de datos de entrenamiento
 *            Columnas: x, y, label
 *
 *  2. JSON → Almacena el estado del modelo entrenado
 *            (slope, intercept, métricas, metadatos)
 *
 * Principio de Responsabilidad Única (S de SOLID):
 *  Solo se encarga de leer/escribir archivos.
 *  La lógica de negocio queda en LinearRegressionService.
 * ============================================================
 */
@Service
public class PersistenceService {

    private static final Logger log = LoggerFactory.getLogger(PersistenceService.class);

    /** Jackson ObjectMapper para serialización/deserialización JSON */
    private final ObjectMapper objectMapper;

    /** Directorio base donde se guardan los archivos de datos */
    @Value("${app.data.directory:data}")
    private String dataDirectory;

    /** Nombre del archivo CSV de entrenamiento */
    @Value("${app.data.training-file:training_data.csv}")
    private String trainingFile;

    /** Nombre del archivo JSON del modelo */
    @Value("${app.data.model-file:model_state.json}")
    private String modelFile;

    /**
     * Constructor: configura Jackson con formato pretty-print.
     */
    public PersistenceService() {
        this.objectMapper = new ObjectMapper();
        // Pretty-print para que el JSON sea legible por humanos
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    // ─── CSV: PUNTOS DE DATOS ─────────────────────────────────────────────────

    /**
     * Guarda una lista de DataPoints en un archivo CSV.
     *
     * Formato del CSV:
     *   x,y,label
     *   1.0,2.5,punto1
     *   2.0,4.8,
     *   ...
     *
     * @param dataPoints lista de puntos a guardar
     * @throws IOException si hay error de escritura
     */
    public void saveDataPointsCSV(List<DataPoint> dataPoints) throws IOException {
        Path filePath = ensureDirectoryAndGetPath(trainingFile);
        log.info("Guardando {} puntos en: {}", dataPoints.size(), filePath);

        try (CSVWriter writer = new CSVWriter(new FileWriter(filePath.toFile()))) {
            // Escribir cabecera
            writer.writeNext(new String[]{"x", "y", "label"});

            // Escribir cada punto
            for (DataPoint p : dataPoints) {
                writer.writeNext(new String[]{
                    String.valueOf(p.getX()),
                    p.getY() != null ? String.valueOf(p.getY()) : "",
                    p.getLabel() != null ? p.getLabel() : ""
                });
            }
        }

        log.info("CSV guardado exitosamente en {}", filePath);
    }

    /**
     * Agrega (append) un DataPoint al final del CSV existente.
     * Si el archivo no existe, lo crea con cabecera.
     *
     * @param point punto a agregar
     * @throws IOException si hay error de escritura
     */
    public void appendDataPointCSV(DataPoint point) throws IOException {
        Path filePath = ensureDirectoryAndGetPath(trainingFile);
        boolean fileExists = Files.exists(filePath);

        try (CSVWriter writer = new CSVWriter(
                new FileWriter(filePath.toFile(), true))) {  // true = append mode

            // Si el archivo es nuevo, escribir cabecera primero
            if (!fileExists) {
                writer.writeNext(new String[]{"x", "y", "label"});
            }

            writer.writeNext(new String[]{
                String.valueOf(point.getX()),
                point.getY() != null ? String.valueOf(point.getY()) : "",
                point.getLabel() != null ? point.getLabel() : ""
            });
        }

        log.debug("Punto agregado al CSV: {}", point);
    }

    /**
     * Carga DataPoints desde el archivo CSV de entrenamiento.
     *
     * @return lista de DataPoints leídos del CSV
     * @throws IOException  si hay error de lectura
     * @throws CsvException si el formato del CSV es inválido
     */
    public List<DataPoint> loadDataPointsCSV() throws IOException, CsvException {
        Path filePath = ensureDirectoryAndGetPath(trainingFile);
        List<DataPoint> points = new ArrayList<>();

        if (!Files.exists(filePath)) {
            log.warn("Archivo CSV no encontrado: {}. Retornando lista vacía.", filePath);
            return points;
        }

        log.info("Cargando datos desde: {}", filePath);

        try (CSVReader reader = new CSVReader(new FileReader(filePath.toFile()))) {
            List<String[]> rows = reader.readAll();

            // Saltar la cabecera (primera fila)
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i);
                if (row.length < 1 || row[0].trim().isEmpty()) continue;

                try {
                    double x = Double.parseDouble(row[0].trim());
                    Double y = (row.length > 1 && !row[1].trim().isEmpty())
                        ? Double.parseDouble(row[1].trim()) : null;
                    String label = (row.length > 2) ? row[2].trim() : "";

                    points.add(DataPoint.builder()
                        .x(x).y(y).label(label).build());

                } catch (NumberFormatException e) {
                    log.warn("Fila {} ignorada por formato inválido: {}", i, String.join(",", row));
                }
            }
        }

        log.info("Cargados {} puntos desde CSV.", points.size());
        return points;
    }

    // ─── JSON: MODELO ENTRENADO ───────────────────────────────────────────────

    /**
     * Persiste el modelo entrenado en un archivo JSON.
     *
     * Ejemplo del JSON generado:
     * {
     *   "slope": 2.5,
     *   "intercept": 0.3,
     *   "rSquared": 0.982,
     *   ...
     * }
     *
     * @param model modelo a guardar
     * @throws IOException si hay error de escritura
     */
    public void saveModelJSON(LinearRegressionModel model) throws IOException {
        Path filePath = ensureDirectoryAndGetPath(modelFile);
        log.info("Guardando modelo en: {}", filePath);
        objectMapper.writeValue(filePath.toFile(), model);
        log.info("Modelo guardado exitosamente.");
    }

    /**
     * Carga el modelo entrenado desde el archivo JSON.
     *
     * @return el modelo cargado, o null si el archivo no existe
     * @throws IOException si hay error de lectura o el JSON es inválido
     */
    public LinearRegressionModel loadModelJSON() throws IOException {
        Path filePath = ensureDirectoryAndGetPath(modelFile);

        if (!Files.exists(filePath)) {
            log.info("Archivo de modelo no encontrado: {}. Empezando sin modelo previo.", filePath);
            return null;
        }

        log.info("Cargando modelo desde: {}", filePath);
        LinearRegressionModel model = objectMapper.readValue(filePath.toFile(), LinearRegressionModel.class);
        log.info("Modelo cargado: {}", model.getEquation());
        return model;
    }

    // ─── UTILIDADES ───────────────────────────────────────────────────────────

    /**
     * Verifica que el directorio de datos exista (lo crea si no).
     * Construye y devuelve el Path completo al archivo.
     *
     * @param filename nombre del archivo
     * @return Path completo al archivo
     * @throws IOException si no se puede crear el directorio
     */
    private Path ensureDirectoryAndGetPath(String filename) throws IOException {
        Path dir = Paths.get(dataDirectory);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
            log.info("Directorio de datos creado: {}", dir.toAbsolutePath());
        }
        return dir.resolve(filename);
    }

    /**
     * Retorna la ruta absoluta del directorio de datos.
     * Útil para mostrar al usuario dónde se guardan los archivos.
     *
     * @return path absoluto como String
     */
    public String getDataDirectoryPath() {
        return Paths.get(dataDirectory).toAbsolutePath().toString();
    }

    /**
     * Verifica si existe el archivo CSV de entrenamiento.
     *
     * @return true si el archivo existe
     */
    public boolean trainingFileExists() {
        return Files.exists(Paths.get(dataDirectory, trainingFile));
    }

    /**
     * Verifica si existe el archivo JSON del modelo.
     *
     * @return true si el archivo existe
     */
    public boolean modelFileExists() {
        return Files.exists(Paths.get(dataDirectory, modelFile));
    }
}
