FROM openjdk:17-jdk-slim

WORKDIR /app

COPY gradle gradle
COPY gradlew .
COPY gradlew.bat .
COPY build.gradle .
COPY settings.gradle .

# gradlew 파일의 line ending 수정 (CRLF -> LF) 및 실행 권한 부여
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

COPY src src

RUN ./gradlew build -x test

EXPOSE 8080

CMD ["java", "-jar", "build/libs/mysql-vs-postgresql-comparison-0.0.1-SNAPSHOT.jar"]
