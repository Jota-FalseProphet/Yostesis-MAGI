FROM eclipse-temurin:17-jdk AS compilar
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B package -DskipTests && mv target/*.jar /magi.jar

FROM eclipse-temurin:17-jre
RUN useradd --system magi
USER magi
COPY --from=compilar /magi.jar /magi.jar
CMD ["java", "-XX:MaxRAMPercentage=60", "-jar", "/magi.jar"]
