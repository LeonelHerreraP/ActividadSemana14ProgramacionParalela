# 🎭 Actor Model + ☁️ Serverless – Akka con AWS Lambda

Este proyecto implementa un **microservicio concurrente y tolerante a fallos** usando el **Modelo de Actores** con **Akka** en Java, desplegado en un entorno **serverless** con **AWS Lambda**.

---

## 📜 Descripción

El sistema está compuesto por:

- **SupervisorActor** → Administra y supervisa un grupo de **WorkerActors**.
- **WorkerActor** → Procesa tareas como suma de números, conversión de strings a mayúsculas y simulación de fallos.
- **Estrategia de supervisión** → Reinicia automáticamente a cualquier worker que falle.
- **AWS Lambda + API Gateway** → Expone un endpoint HTTP que recibe JSON, despacha trabajo a los actores y devuelve resultados.

---

## 📂 Estructura del proyecto

```

Actividad14ProgramacionParalela/
├── src/main/java/app/actors/        # Clases de actores y mensajes
│   ├── SupervisorActor.java
│   ├── WorkerActor.java
│   └── Task.java
├── src/main/java/app/handler/       # Manejador de AWS Lambda
│   └── LambdaHandler.java
├── pom.xml                          # Configuración Maven
└── README.md

````

---

## ⚙️ Requisitos

- **Java** 21+ (proyecto configurado para Java 24 en `pom.xml`)
- **Maven** 3.8+
- **Cuenta AWS** con permisos para AWS Lambda y API Gateway
- **AWS CLI** configurado
- **Docker** *(opcional para pruebas locales con Lambda)*

---

## 🚀 Instalación y ejecución local

1. **Clonar el repositorio**
   ```bash
   git clone https://github.com/usuario/actividad14-actor-model-serverless.git
   cd actividad14-actor-model-serverless

2. **Compilar y empaquetar con Maven**

   ```bash
   mvn clean package
   ```

   Esto generará un archivo JAR “fat” en:

   ```
   target/Actividad14ProgramacionParalela-1.0.0-shaded.jar
   ```

3. **Ejecutar pruebas locales**
   *(Opcional, si tienes un main para testear los actores fuera de Lambda)*:

   ```bash
   java -jar target/Actividad14ProgramacionParalela-1.0.0-shaded.jar
   ```

---

## ☁️ Despliegue en AWS Lambda

1. **Crear la función Lambda**

   ```bash
   aws lambda create-function \
     --function-name ActorModelService \
     --runtime java21 \
     --role arn:aws:iam::ID_CUENTA:role/ROLE_LAMBDA \
     --handler app.handler.LambdaHandler \
     --zip-file fileb://target/Actividad14ProgramacionParalela-1.0.0-shaded.jar
   ```

2. **Configurar API Gateway**

   * Crear un endpoint HTTP POST.
   * Integrarlo con la función Lambda creada.
   * Habilitar CORS si es necesario.

---

## 📬 Ejemplo de uso

**Petición POST:**

```json
{
  "op": "sum",
  "data": [1, 2, 3]
}
```

**Respuesta:**

```json
{
  "result": 6,
  "worker": "df54f325-8f11-4bc2-bd93..."
}
```

**Operaciones disponibles:**

* `"sum"` → Suma numérica.
* `"upper"` → Texto en mayúsculas.
* `"fail"` → Simula un fallo para probar reinicio de workers.

---

## 🔍 Arquitectura

```
Cliente HTTP
   │ POST JSON
   ▼
API Gateway
   ▼
AWS Lambda (Java + Akka)
   ▼
SupervisorActor
   ├── WorkerActor #1
   ├── WorkerActor #2
   └── ...
```

---

## 🛡️ Tolerancia a fallos

* Estrategia `Restart` en Akka → cualquier worker que falle se reinicia automáticamente.
* Ejemplo de log:

  ```
  ERROR WorkerActor - Simulated crash by request.
  INFO  RestartSupervisor - Restarting worker...
  ```

## 👨‍💻 Autor

**Leonel Herrera** – Proyecto académico para la actividad de **Programación Paralela y Distribuida – Semana 14**.
