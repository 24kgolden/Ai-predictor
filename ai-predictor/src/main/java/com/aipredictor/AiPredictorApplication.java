package com.aipredictor;

import com.aipredictor.view.ConsoleView;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

/**
 * ============================================================
 * CLASE PRINCIPAL - Punto de entrada de la aplicación
 * ============================================================
 *
 * Responsabilidades:
 *  1. Iniciar el contexto de Spring Boot (servidor REST en puerto 8080)
 *  2. Lanzar la interfaz de consola interactiva en un hilo separado
 *
 * Patrón usado: Application Entry Point + IoC Container (Spring)
 * ============================================================
 */
@SpringBootApplication
public class AiPredictorApplication {

    /**
     * Método main: arranca Spring Boot y luego lanza la consola.
     *
     * @param args argumentos de línea de comandos (no requeridos)
     */
    public static void main(String[] args) {

        // 1. Iniciar Spring Boot y obtener el contexto de la aplicación
        //    Esto levanta el servidor Tomcat embebido en puerto 8080
        ApplicationContext context = SpringApplication.run(AiPredictorApplication.class, args);

        // 2. Obtener el bean ConsoleView del contexto Spring
        //    (Spring lo habrá inyectado con sus dependencias automáticamente)
        ConsoleView consoleView = context.getBean(ConsoleView.class);

        // 3. Lanzar la consola en un hilo separado para que no bloquee
        //    al servidor REST
        Thread consoleThread = new Thread(() -> {
            consoleView.start();
        }, "console-ui-thread");

        // Hilo daemon: se cierra automáticamente cuando la JVM termina
        consoleThread.setDaemon(true);
        consoleThread.start();

        System.out.println("\n╔══════════════════════════════════════════════╗");
        System.out.println("║     AI PREDICTOR - Sistema iniciado          ║");
        System.out.println("║  REST API → http://localhost:8080/api        ║");
        System.out.println("║  Consola  → Activa en terminal               ║");
        System.out.println("╚══════════════════════════════════════════════╝\n");
    }
}
