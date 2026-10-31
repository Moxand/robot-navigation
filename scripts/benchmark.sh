#!/bin/sh
# Lance le benchmark en console ; résultats dans data/results/benchmark.csv
cd "$(dirname "$0")/.." || exit 1
mvn -q -DskipTests package && java -jar target/robot-navigation-1.0.0.jar --benchmark
