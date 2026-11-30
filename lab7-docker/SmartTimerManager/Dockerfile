# ===== Etapa 1: compilarea aplicației =====
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -q package -DskipTests dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib

# ===== Etapa 2: rularea aplicației =====
FROM eclipse-temurin:21-jre-noble
RUN apt-get update && apt-get install -y --no-install-recommends \
    xvfb x11vnc novnc websockify \
    libgtk-3-0t64 libgl1 libxtst6 libxxf86vm1 fonts-dejavu \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/target/classes ./classes
COPY --from=build /app/target/lib ./lib
ENV DISPLAY=:99
EXPOSE 6080
CMD Xvfb :99 -screen 0 1280x900x24 & sleep 2 && \
    java -Dprism.order=sw --module-path lib:classes -m md.utm.smarttimermanager/md.utm.smarttimermanager.Launcher & \
    x11vnc -display :99 -forever -nopw -shared -quiet & \
    websockify --web=/usr/share/novnc 6080 localhost:5900