package com.aipredictor.view;

import com.aipredictor.model.DataPoint;
import com.aipredictor.model.LinearRegressionModel;
import com.aipredictor.model.PredictionResult;
import com.aipredictor.service.ModelOrchestrator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * ============================================================
 * VISTA: ConsoleView
 * ============================================================
 *
 * Interfaz de usuario interactiva en consola/terminal.
 * Muestra un menú ASCII con opciones y recibe entrada del usuario.
 *
 * Menú principal:
 *  [1] Entrenar modelo (ingresar datos manualmente)
 *  [2] Agregar punto y re-entrenar
 *  [3] Realizar predicción
 *  [4] Ver estado del modelo
 *  [5] Ver datos guardados
 *  [6] Reiniciar modelo
 *  [0] Salir
 *
 * Patrón: MVC → Esta clase es la Vista (V).
 * Principio: SRP → Solo gestiona la interacción con el usuario.
 * ============================================================
 */
@Component  // Spring Bean: permite inyección de dependencias
public class ConsoleView {

    private static final Logger log = LoggerFactory.getLogger(ConsoleView.class);

    /** Coordina las operaciones de IA y persistencia */
    private final ModelOrchestrator orchestrator;

    /** Scanner para leer entrada del usuario */
    private final Scanner scanner;

    /** Controla el bucle principal del menú */
    private boolean running;

    @Autowired
    public ConsoleView(ModelOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
        this.scanner      = new Scanner(System.in);
        this.running      = true;
    }

    // ─── BUCLE PRINCIPAL ──────────────────────────────────────────────────────

    /**
     * Inicia la interfaz de consola y ejecuta el bucle del menú.
     * Se llama desde un hilo separado en AiPredictorApplication.
     */
    public void start() {
        // Esperar un momento a que Spring termine de levantar el servidor
        sleep(1500);

        printBanner();

        while (running) {
            printMenu();
            String option = readLine("Selecciona una opción: ").trim();
            processOption(option);
        }

        System.out.println("\n ¡Hasta luego! El servidor REST sigue activo.");
    }

    // ─── MENÚ PRINCIPAL ───────────────────────────────────────────────────────

    /**
     * Imprime el banner de bienvenida al iniciar la aplicación.
     */
    private void printBanner() {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║      AI PREDICTOR - Regresión Lineal Simple       ║");
        System.out.println("║     Reconocimiento de Patrones y Predicción          ║");
        System.out.println("╚══════════════════════════════════════════════════════╝");
        System.out.println("  Servidor REST activo en: http://localhost:8080/api");
        System.out.println("  Datos en: " + orchestrator.getDataDirectory());

        // Mostrar si hay modelo previo cargado
        if (orchestrator.isModelTrained()) {
            LinearRegressionModel m = orchestrator.getCurrentModel();
            System.out.println("\n   Modelo previo cargado: " + m.getEquation());
            System.out.println("     R² = " + String.format("%.4f", m.getRSquared())
                + " | " + m.getModelQuality());
        } else {
            System.out.println("\n    No hay modelo entrenado. Usa la opción [1].");
        }
        System.out.println();
    }

    /**
     * Imprime el menú de opciones disponibles.
     */
    private void printMenu() {
        String modelStatus = orchestrator.isModelTrained() ? " Entrenado" : " Sin entrenar";
        System.out.println("\n┌─────────────────────────────────────────────────┐");
        System.out.println("│           MENÚ PRINCIPAL  [" + modelStatus + "]     │");
        System.out.println("├─────────────────────────────────────────────────┤");
        System.out.println("│  [1] Entrenar modelo con nuevos datos           │");
        System.out.println("│  [2] Agregar un punto y re-entrenar             │");
        System.out.println("│  [3] Realizar predicción                        │");
        System.out.println("│  [4] Ver estado del modelo                      │");
        System.out.println("│  [5] Ver datos guardados (CSV)                  │");
        System.out.println("│  [6] Reiniciar modelo                           │");
        System.out.println("│  [0] Salir de la consola                        │");
        System.out.println("└─────────────────────────────────────────────────┘");
    }

    /**
     * Procesa la opción seleccionada por el usuario.
     *
     * @param option String ingresada por el usuario
     */
    private void processOption(String option) {
        switch (option) {
            case "1" -> handleTrain();
            case "2" -> handleAddAndRetrain();
            case "3" -> handlePredict();
            case "4" -> handleModelStatus();
            case "5" -> handleViewData();
            case "6" -> handleReset();
            case "0" -> running = false;
            default  -> System.out.println("    Opción inválida. Ingresa un número del 0 al 6.");
        }
    }

    // ─── OPCIONES DEL MENÚ ────────────────────────────────────────────────────

    /**
     * Opción [1]: Recolecta múltiples puntos del usuario y entrena el modelo.
     */
    private void handleTrain() {
        System.out.println("\n ENTRENAR MODELO");
        System.out.println("─────────────────────────────────────────────────");
        System.out.println("Ingresa los puntos de datos (X, Y).");
        System.out.println("Ejemplo de casos de uso:");
        System.out.println("  X = horas estudiadas → Y = calificación");
        System.out.println("  X = metros² de casa  → Y = precio (miles)");
        System.out.println("  X = temperatura °C   → Y = ventas de helados");
        System.out.println();

        List<DataPoint> points = new ArrayList<>();
        int count = 1;

        while (true) {
            System.out.println("  Punto #" + count + " (o escribe 'listo' para terminar):");
            String xInput = readLine("    X = ").trim();

            if (xInput.equalsIgnoreCase("listo") || xInput.equalsIgnoreCase("fin")) {
                break;
            }

            try {
                double x = Double.parseDouble(xInput);
                double y = Double.parseDouble(readLine("    Y = ").trim());
                String label = readLine("    Etiqueta (opcional): ").trim();

                DataPoint point = DataPoint.builder().x(x).y(y).label(label).build();
                points.add(point);
                System.out.println("    ✓ Punto agregado: " + point);
                count++;

            } catch (NumberFormatException e) {
                System.out.println("     Valor inválido. Ingresa un número decimal.");
            }
        }

        if (points.size() < 2) {
            System.out.println("\n  Se necesitan al menos 2 puntos. Operación cancelada.");
            return;
        }

        System.out.println("\n Entrenando con " + points.size() + " puntos...");

        try {
            LinearRegressionModel model = orchestrator.trainAndSave(points);
            System.out.println("\n ¡ENTRENAMIENTO EXITOSO!");
            System.out.println(model);
        } catch (Exception e) {
            System.out.println("\n Error durante el entrenamiento: " + e.getMessage());
        }
    }

    /**
     * Opción [2]: Agrega un solo punto y re-entrena el modelo.
     */
    private void handleAddAndRetrain() {
        System.out.println("\n AGREGAR PUNTO Y RE-ENTRENAR");
        System.out.println("─────────────────────────────────────────────────");

        try {
            double x = Double.parseDouble(readLine("  Nuevo valor X: ").trim());
            double y = Double.parseDouble(readLine("  Nuevo valor Y: ").trim());
            String label = readLine("  Etiqueta (opcional): ").trim();

            DataPoint point = DataPoint.builder().x(x).y(y).label(label).build();
            System.out.println("\n Agregando y re-entrenando...");

            LinearRegressionModel model = orchestrator.addDataPointAndRetrain(point);
            System.out.println("\n Modelo actualizado:");
            System.out.println(model);

        } catch (NumberFormatException e) {
            System.out.println("\n Valor inválido. Ingresa números decimales.");
        } catch (Exception e) {
            System.out.println("\n Error: " + e.getMessage());
        }
    }

    /**
     * Opción [3]: Realiza una predicción para un X dado.
     */
    private void handlePredict() {
        System.out.println("\n REALIZAR PREDICCIÓN");
        System.out.println("─────────────────────────────────────────────────");

        if (!orchestrator.isModelTrained()) {
            System.out.println(" El modelo no está entrenado. Usa la opción [1] primero.");
            return;
        }

        try {
            String input = readLine("  Ingresa el valor de X para predecir: ").trim();
            double x = Double.parseDouble(input);

            PredictionResult result = orchestrator.predict(x);
            System.out.println(result);

        } catch (NumberFormatException e) {
            System.out.println(" Valor inválido. Ingresa un número decimal.");
        } catch (Exception e) {
            System.out.println(" Error al predecir: " + e.getMessage());
        }
    }

    /**
     * Opción [4]: Muestra el estado completo del modelo actual.
     */
    private void handleModelStatus() {
        System.out.println("\n ESTADO DEL MODELO");
        System.out.println("─────────────────────────────────────────────────");
        LinearRegressionModel model = orchestrator.getCurrentModel();

        if (!model.isTrained()) {
            System.out.println(" El modelo no ha sido entrenado aún.");
            System.out.println("   Usa la opción [1] para entrenar.");
            return;
        }

        System.out.println(model);
        System.out.println();
        System.out.println("  Endpoints REST disponibles:");
        System.out.println("  → GET  http://localhost:8080/api/model/status");
        System.out.println("  → POST http://localhost:8080/api/predict   {\"x\": <valor>}");
    }

    /**
     * Opción [5]: Muestra los puntos de datos almacenados en el CSV.
     */
    private void handleViewData() {
        System.out.println("\n DATOS GUARDADOS (CSV)");
        System.out.println("─────────────────────────────────────────────────");
        System.out.println("  Directorio: " + orchestrator.getDataDirectory());

        List<DataPoint> data = orchestrator.loadStoredData();

        if (data.isEmpty()) {
            System.out.println("  No hay datos guardados aún.");
            return;
        }

        System.out.printf("\n  %-6s %-15s %-15s %s%n", "Nº", "X", "Y", "Etiqueta");
        System.out.println("  " + "─".repeat(55));

        for (int i = 0; i < data.size(); i++) {
            DataPoint p = data.get(i);
            String yStr = p.getY() != null ? String.format("%-15.4f", p.getY()) : "?              ";
            System.out.printf("  %-6d %-15.4f %s %s%n",
                (i + 1), p.getX(), yStr, p.getLabel() != null ? p.getLabel() : "");
        }

        System.out.println("  " + "─".repeat(55));
        System.out.println("  Total: " + data.size() + " puntos");
    }

    /**
     * Opción [6]: Reinicia el modelo en memoria.
     */
    private void handleReset() {
        System.out.println("\n REINICIAR MODELO");
        System.out.println("─────────────────────────────────────────────────");
        String confirm = readLine("  ¿Confirmas? Los archivos CSV/JSON no se borran. (s/N): ").trim();

        if (confirm.equalsIgnoreCase("s") || confirm.equalsIgnoreCase("si")) {
            orchestrator.resetModel();
            System.out.println("   Modelo reiniciado en memoria.");
        } else {
            System.out.println("  Operación cancelada.");
        }
    }

    // ─── UTILIDADES DE CONSOLA ────────────────────────────────────────────────

    /**
     * Lee una línea de texto del usuario mostrando un prompt.
     *
     * @param prompt texto a mostrar antes de esperar entrada
     * @return texto ingresado por el usuario (nunca null)
     */
    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine() : "";
    }

    /**
     * Pausa el hilo el tiempo indicado (para sincronización al iniciar).
     *
     * @param millis milisegundos a esperar
     */
    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
