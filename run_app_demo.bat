@echo off
echo Starting Internal Staff Management Utility in Demo Mode (H2 MySQL-compatible)...
mvn compile exec:java -Dexec.args="--demo"
pause
