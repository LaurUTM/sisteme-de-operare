FROM eclipse-temurin:17-jdk-jammy AS build

RUN apt-get update && apt-get install -y --no-install-recommends maven \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp javafx:jlink

FROM ubuntu:22.04

RUN apt-get update && apt-get install -y --no-install-recommends \
    libgtk-3-0 \
    libxtst6 \
    libgl1 \
    libgl1-mesa-dri \
    fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/target/app /opt/app

ENV JAVA_TOOL_OPTIONS="-Dprism.order=sw"

ENTRYPOINT ["/opt/app/bin/app"]
