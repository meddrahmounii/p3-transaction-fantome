@echo off
cd /d "%~dp0"
for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-21*") do set "PATH=%%D\bin;%PATH%"
javac -version
javac -encoding UTF-8 *.java
if errorlevel 1 goto fin
if exist logs rmdir /s /q logs

echo === 1. Virement avec arret du serveur : attendu UNKNOWN
start "Serveur 1" cmd /k java ServerV0 --crash-after-commit
timeout /t 3 >nul
java Client "TX|TX_ORION_927|A|B|30"
pause

echo === 2. Redemarrage : attendu A=70 B=80
start "Serveur 2" cmd /k java ServerV0
timeout /t 3 >nul
java Client "BAL|A"
java Client "BAL|B"
pause

echo === 3. Relance identique et autre virement
start "" /b java Client "TX|TX_ORION_927|A|B|30"
start "" /b java Client "TX|TX_LYRA_001|B|A|10"
timeout /t 5 >nul
echo Attendu : A=80 B=70
java Client "BAL|A"
java Client "BAL|B"
pause

echo === 4. Meme identifiant avec 35 : attendu ERR ID_COLLISION
java Client "TX|TX_ORION_927|A|B|35"
java Client "BAL|A"
java Client "BAL|B"
pause

echo === 5. Controleur : attendu CONFORME
java Controller

:fin
pause
