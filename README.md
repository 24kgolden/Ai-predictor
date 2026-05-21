<div align="center">

<img src="https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white"/>
<img src="https://img.shields.io/badge/Spring%20Boot-3.2.3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white"/>
<img src="https://img.shields.io/badge/Maven-3.8+-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white"/>
<img src="https://img.shields.io/badge/REST%20API-8080-00BFFF?style=for-the-badge&logo=fastapi&logoColor=white"/>
<img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge"/>

<br/><br/>

```
    ___    ____     ____  ____  __________  ____________________  ____
   /   |  /  _/    / __ \/ __ \/ ____/ __ \/  _/ ____/_  __/ __ \/ __ \
  / /| |  / /     / /_/ / /_/ / __/ / / / // // /     / / / / / / /_/ /
 / ___ |_/ /     / ____/ _, _/ /___/ /_/ // // /___  / / / /_/ / _, _/
/_/  |_/___/    /_/   /_/ |_/_____/_____/___/\____/ /_/  \____/_/ |_|
```

### Sistema de Reconocimiento de Patrones y Predicción — escrito en Java

</div>

---

## Vista previa

```

      AI PREDICTOR - Regresión Lineal Simple       
  REST API → http://localhost:8080/api               
  Consola  → Activa en terminal                      

  Directorio de datos: /home/usuario/ai-predictor/data
   Modelo previo cargado: ŷ = 2.0082x + 0.0500
     R² = 0.9994 | Excelente


           MENÚ PRINCIPAL  [ Entrenado]         

  [1] Entrenar modelo con nuevos datos           
  [2] Agregar un punto y re-entrenar             
  [3] Realizar predicción                        
  [4] Ver estado del modelo                      
  [5] Ver datos guardados (CSV)                  
  [6] Reiniciar modelo                           
  [0] Salir de la consola                        

```

---

## Características

| Función | Descripción |
|---------|-------------|
|  Algoritmo OLS | Regresión lineal implementada desde cero, sin librerías externas de ML |
|  Métricas completas | R², MSE, MAE e intervalo de confianza al 95% automático |
|  API REST | 7 endpoints listos para consumir con Spring Boot |
|  Consola interactiva | Menú ASCII en tiempo real corriendo en hilo separado |
|  Persistencia automática | Datos en CSV + modelo entrenado en JSON |
|  Aprendizaje incremental | Agrega puntos y re-entrena sin perder historial |
|  Manejo de errores | Handler global con respuestas JSON uniformes |
|  Tests unitarios | Cobertura con JUnit 5 sobre el núcleo de IA |

---

## Instalación

### Opción 1 — Maven (recomendado)

```bash
git clone https://github.com/tu-usuario/ai-predictor.git
cd ai-predictor
mvn clean install
mvn spring-boot:run
```

### Opción 2 — JAR ejecutable

```bash
mvn package -DskipTests
java -jar target/ai-predictor-1.0.0.jar
```

### Opción 3 — Alias rápido

```bash
echo 'alias aipredictor="java -jar /ruta/a/ai-predictor-1.0.0.jar"' >> ~/.bashrc
source ~/.bashrc
```

---

## Ejemplos de uso — Consola

```bash
# Al ejecutar, arranca simultáneamente la consola y la API REST
mvn spring-boot:run

# Entrenar con tus datos (opción 1 del menú)
Punto #1:  X = 1    Y = 2.1    Etiqueta: Semana 1
Punto #2:  X = 3    Y = 5.9    Etiqueta: Semana 3
Punto #3:  X = 5    Y = 10.1
listo

# Resultado del entrenamiento
 ENTRENAMIENTO EXITOSO!
  Ecuación    : ŷ = 2.0082x + 0.0500
  R²          : 0.9994 (Excelente)
  MSE         : 0.0089
  Datos usados: 3

# Predicción (opción 3 del menú)
Ingresa el valor de X: 8

 RESULTADO DE PREDICCIÓN 
  Entrada (X)    : 8.0000                  
  Predicción (Ŷ) : 16.1156                 
  Intervalo 95%  : [15.9272, 16.3040]      
  Ecuación       : ŷ = 2.0082x + 0.0500   
  Calidad (R²)   : 0.9994 - Excelente      

```

---

## API REST — Endpoints

Base URL: `http://localhost:8080/api`

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| `GET` | `/model/status` | Estado y métricas del modelo actual |
| `GET` | `/data` | Lista los datos guardados en CSV |
| `POST` | `/model/train` | Entrena con lista de DataPoints |
| `POST` | `/model/train/add` | Agrega un punto y re-entrena |
| `POST` | `/predict` | Predicción para un valor X |
| `POST` | `/predict/batch` | Predicción en lote para varios X |
| `DELETE` | `/model/reset` | Reinicia el modelo en memoria |

### Ejemplos con cURL

```bash
# Entrenar el modelo
curl -X POST http://localhost:8080/api/model/train \
  -H "Content-Type: application/json" \
  -d '{"dataPoints":[{"x":1,"y":2.1},{"x":3,"y":5.9},{"x":5,"y":10.1}]}'

# Predicción simple
curl -X POST http://localhost:8080/api/predict \
  -H "Content-Type: application/json" \
  -d '{"x": 6.0}'

# Predicción en lote
curl -X POST http://localhost:8080/api/predict/batch \
  -H "Content-Type: application/json" \
  -d '{"values": [3.0, 5.0, 7.0, 10.0]}'

# Ver estado del modelo
curl http://localhost:8080/api/model/status
```

### Respuesta de predicción

```json
{
  "inputX": 6.0,
  "predictedY": 12.1,
  "confidenceLow": 11.9,
  "confidenceHigh": 12.3,
  "equation": "ŷ = 2.0082x + 0.0500",
  "modelRSquared": 0.9994,
  "modelQuality": "Excelente (R²≥0.90)",
  "predictedAt": "2025-05-20 10:30:00"
}
```

---

## Matemática del algoritmo

El sistema implementa **Regresión Lineal Simple con OLS** de forma completamente analítica:

```
Modelo:        ŷ = slope · x + intercept

slope     =  Σ[(xi − x̄)(yi − ȳ)]  /  Σ[(xi − x̄)²]
intercept =  ȳ − slope · x̄

R²  =  1 − (SS_residual / SS_total)   → calidad del ajuste [0.0 – 1.0]
MSE =  Σ(yi − ŷi)² / n               → error cuadrático medio
MAE =  Σ|yi − ŷi| / n                → error absoluto medio

Intervalo de confianza (~95%):   ŷ ± 2·√MSE
```

| R² | Calidad del modelo |
|----|-------------------|
| ≥ 0.90 | Excelente |
| ≥ 0.70 | Bueno |
| ≥ 0.50 | Aceptable |
| ≥ 0.30 | Débil |
| < 0.30 | Muy pobre — datos posiblemente no lineales |

---

## Persistencia de datos

Al entrenar, se crean automáticamente en el directorio `data/`:

```
data/
 training_data.csv     ← Puntos de entrenamiento (x, y, label)
 model_state.json      ← Parámetros del modelo entrenado
```

**Formato CSV:**
```csv
x,y,label
1.0,2.1,Semana 1
2.0,4.0,Semana 2
3.0,5.9,Semana 3
```

**Formato JSON del modelo:**
```json
{
  "slope": 2.0082,
  "intercept": 0.0500,
  "rSquared": 0.9994,
  "mse": 0.0089,
  "mae": 0.0742,
  "trainingDataSize": 5,
  "trainedAt": "2025-05-20 10:30:00",
  "trained": true
}
```

> El modelo se recarga automáticamente cada vez que la aplicación inicia.

---

## Requisitos

- **Java 17 o superior** (JDK para compilar, JRE para ejecutar)
- **Maven 3.8+**
- Linux, macOS o Windows con terminal ANSI
- NetBeans 19+ o IntelliJ IDEA (plugin Lombok requerido)

```bash
# Verificar versiones
java -version
mvn -version

# Instalar Java en Ubuntu/Debian
sudo apt install openjdk-17-jdk
```

---

## Estructura del proyecto

```
ai-predictor/
 pom.xml
 data/
    training_data.csv
    model_state.json
 src/
     main/
        java/com/aipredictor/
           AiPredictorApplication.java    ← Punto de entrada (main)
           model/
              DataPoint.java             ← Punto de datos (x, y, label)
              LinearRegressionModel.java ← Estado del modelo entrenado
              PredictionResult.java      ← Resultado con intervalo de confianza
              TrainingRequest.java       ← DTO para el endpoint de entrenamiento
           service/
              LinearRegressionService.java  ← Algoritmo OLS (núcleo de IA)
              PersistenceService.java    ← Lectura/escritura CSV y JSON
              ModelOrchestrator.java     ← Coordinador (patrón Facade)
           controller/
              PredictorController.java   ← Endpoints REST
              GlobalExceptionHandler.java ← Manejo centralizado de errores
           view/
              ConsoleView.java           ← Menú interactivo en terminal
           utils/
               MathUtils.java             ← Correlación de Pearson, normalización
               DataValidator.java         ← Reglas de validación reutilizables
        resources/
            application.properties
     test/
         java/com/aipredictor/service/
             LinearRegressionServiceTest.java  ← Tests JUnit 5
```

---

## Dependencias Maven

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.2.3</version>
</parent>
```

| Dependencia | Versión | Uso |
|-------------|---------|-----|
| `spring-boot-starter-web` | 3.2.3 | Servidor Tomcat embebido + REST |
| `spring-boot-starter-validation` | 3.2.3 | Validación con `@Valid` |
| `jackson-databind` | 2.16.1 | Serialización/deserialización JSON |
| `opencsv` | 5.9 | Lectura y escritura de archivos CSV |
| `lombok` | 1.18.30 | Reducción de boilerplate (`@Data`, `@Builder`) |
| `spring-boot-starter-test` | 3.2.3 | JUnit 5 + Mockito |

---

## Licencia

Este proyecto está bajo la licencia **MIT**. Puedes usarlo, modificarlo y distribuirlo libremente.

---

<div align="center">

Desarrollado con Java 17 · Spring Boot 3.2 · Maven · Algoritmo OLS implementado desde cero

</div>
