FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY *.java ./
COPY database/ ./database/
COPY web/ ./web/

ENV LANG=C.UTF-8
RUN javac -encoding UTF-8 *.java

EXPOSE 10000

CMD ["java", "Server"]
