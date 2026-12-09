# Etapa 1: compilam codul Java (imagine cu JDK = compilator)
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY src/ src/
RUN javac -d out src/*.java

# Etapa 2: imaginea finala, doar cu JRE (mai mica) + iptables pentru firewall
FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache iptables tzdata
WORKDIR /app
COPY --from=build /app/out/ .
EXPOSE 8080 9090
CMD ["java", "Main"]
