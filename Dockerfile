FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 banking
COPY target/banking-app.jar app.jar
USER banking
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75.0","-jar","/app/app.jar"]
