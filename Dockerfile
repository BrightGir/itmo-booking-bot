FROM gradle:9.0-jdk17 AS build
WORKDIR /app

COPY kot-booking-itmo/build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle

RUN gradle dependencies --no-daemon || return 0

COPY kot-booking-itmo/build.gradle.kts ./kot-booking-itmo/
COPY kot-booking-itmo/src ./kot-booking-itmo/src
COPY kot-booking-core/build.gradle.kts ./kot-booking-core/
COPY kot-booking-core/src ./kot-booking-core/src

RUN gradle :kot-booking-itmo:shadowJar --no-daemon

# without building string
# COPY kot-booking-itmo/build ./kot-booking-itmo/build

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN apk add --no-cache sqlite
COPY kot-booking-itmo/db-init.sql /app/db-init.sql
RUN mkdir -p /app/data

RUN sqlite3 /app/data/kot-booking.db < /app/db-init.sql
RUN apk del sqlite && rm /app/db-init.sql

COPY --from=build /app/kot-booking-itmo/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]