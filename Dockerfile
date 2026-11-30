# Etapa 1: Compilar el .war con Maven y Java 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Etapa 2: Ejecutar en Tomcat 10.1 como aplicación raíz (/)
FROM tomcat:10.1-jdk17-temurin
ENV JAVA_OPTS="-Xms128m -Xmx320m"
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/target/*.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
CMD ["catalina.sh", "run"]
