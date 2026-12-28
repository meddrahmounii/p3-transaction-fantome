#!/usr/bin/env bash
# Cas TX_ORION_927 : arrêt après enregistrement, relance concurrente, collision, contrôle.
set -e
cd "$(dirname "$0")/.."
javac -encoding UTF-8 *.java
rm -rf logs
bal() { java Client "BAL|A"; java Client "BAL|B"; }

java ServerV0 --crash-after-commit &
sleep 1
java Client "TX|TX_ORION_927|A|B|30"        # attendu : UNKNOWN
wait $! || true

java ServerV0 &
SERVER=$!
trap 'kill $SERVER' EXIT
sleep 1
bal                                         # attendu : A=70 B=80
java Client "TX|TX_ORION_927|A|B|30" &      # attendu : OK, sans second débit
RETRY=$!
java Client "TX|TX_LYRA_001|B|A|10" &       # autre virement en même temps
OTHER=$!
wait $RETRY $OTHER
bal                                         # attendu : A=80 B=70
java Client "TX|TX_ORION_927|A|B|35"        # attendu : ERR|ID_COLLISION
bal                                         # attendu : A=80 B=70
java Controller                             # attendu : CONFORME

# Journal falsifié : le contrôleur doit détecter le double débit.
cp logs/journal.log logs/journal.ok
echo "TX|TX_ORION_927|A|B|30|50|100" >> logs/journal.log
java Controller && echo "ECHEC DU TEST" || echo "Double débit bien détecté"
mv logs/journal.ok logs/journal.log
