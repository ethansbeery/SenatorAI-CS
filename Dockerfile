FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY *.java ./
COPY database/ ./database/
COPY web/ ./web/

RUN javac *.java

EXPOSE 10000

CMD ["java", "Server"]