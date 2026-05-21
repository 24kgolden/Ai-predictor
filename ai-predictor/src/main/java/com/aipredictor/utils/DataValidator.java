package com.aipredictor.utils;

import com.aipredictor.model.DataPoint;

import java.util.List;

/**
 * ============================================================
 * UTILIDADES: DataValidator
 * ============================================================
 *
 * Clase utilitaria para validar datos de entrada antes
 * de pasarlos al modelo de IA.
 *
 * Centraliza todas las reglas de validación para evitar
 * duplicación de código entre servicios y controladores.
 * ============================================================
 */
public final class DataValidator {

    private DataValidator() {}

    /**
     * Valida que una lista de DataPoints sea apta para entrenamiento.
     *
     * Verifica:
     *  - La lista no es null ni está vacía
     *  - Hay al menos 2 puntos etiquetados
     *  - Ningún valor X o Y es NaN o Infinity
     *  - Hay variación en X (no todos los X son iguales)
     *
     * @param points lista de puntos a validar
     * @throws IllegalArgumentException con mensaje descriptivo si hay error
     */
    public static void validateForTraining(List<DataPoint> points) {
        if (points == null || points.isEmpty()) {
            throw new IllegalArgumentException("La lista de datos no puede ser vacía.");
        }

        long labeledCount = points.stream().filter(DataPoint::isLabeled).count();
        if (labeledCount < 2) {
            throw new IllegalArgumentException(
                "Se necesitan al menos 2 puntos con valor Y. Solo hay: " + labeledCount
            );
        }

        // Verificar NaN e Infinity
        for (DataPoint p : points) {
            if (!isFiniteNumber(p.getX())) {
                throw new IllegalArgumentException("Valor X inválido: " + p.getX());
            }
            if (p.getY() != null && !isFiniteNumber(p.getY())) {
                throw new IllegalArgumentException("Valor Y inválido: " + p.getY());
            }
        }

        // Verificar variación en X
        double firstX = points.get(0).getX();
        boolean allSame = points.stream().allMatch(p -> p.getX() == firstX);
        if (allSame) {
            throw new IllegalArgumentException(
                "Todos los valores de X son iguales (" + firstX +
                "). La regresión lineal requiere variación en X."
            );
        }
    }

    /**
     * Verifica si un valor es un número finito (no NaN, no Infinity).
     *
     * @param value valor a verificar
     * @return true si es un número finito válido
     */
    public static boolean isFiniteNumber(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    /**
     * Valida que un valor X sea apropiado para predicción.
     *
     * @param x valor a verificar
     * @throws IllegalArgumentException si X es NaN o Infinity
     */
    public static void validatePredictionInput(double x) {
        if (!isFiniteNumber(x)) {
            throw new IllegalArgumentException(
                "El valor X para predicción es inválido: " + x
            );
        }
    }
}
