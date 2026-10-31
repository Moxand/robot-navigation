#!/bin/sh
# Lance l'application graphique (nécessite JDK 17+ et Maven)
cd "$(dirname "$0")/.." || exit 1
mvn -q -DskipTests package && java -jar target/robot-navigation-1.0.0.jar
