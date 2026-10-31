@echo off
cd /d "%~dp0.."
call mvn -q -DskipTests package
java -jar target\robot-navigation-1.0.0.jar --benchmark
