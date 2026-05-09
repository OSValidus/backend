# Etapa 1: Construcción (Build)
FROM eclipse-temurin:23-jdk AS build
WORKDIR /app

# Copiamos los archivos necesarios para descargar dependencias primero
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

# Damos permisos de ejecución al wrapper de Maven (soluciona tu error de "permiso denegado")
RUN chmod +x ./mvnw

# Descargamos las dependencias (esto mejora la caché de Docker)
RUN ./mvnw dependency:go-offline

# Copiamos el resto del código fuente
COPY src src

# Compilamos el proyecto saltando los tests para un despliegue más rápido
RUN ./mvnw clean package -DskipTests

# Etapa 2: Ejecución (Run)
FROM eclipse-temurin:23-jdk
WORKDIR /app

# Copiamos solo el .jar generado en la etapa anterior
COPY --from=build /app/target/*.jar app.jar

# Exponemos el puerto por defecto de Spring Boot
EXPOSE 8080

# Comando para ejecutar la aplicación
ENTRYPOINT ["java", "-jar", "app.jar"]
