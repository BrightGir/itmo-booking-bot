FROM gradle:9.0-jdk17 AS build
WORKDIR /app

COPY . .

RUN gradle dependencies --no-daemon || return 0

RUN gradle :kot-booking-itmo:shadowJar --no-daemon


FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN apk add --no-cache sqlite

RUN mkdir -p /data

COPY kot-booking-itmo/db-init.sql /data/db-init.sql
RUN sqlite3 /data/kot-booking.db < /data/db-init.sql
RUN apk del sqlite && rm /data/db-init.sql

COPY --from=build /app/kot-booking-itmo/build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]