# P3 : Transaction fantôme


Réalisé par : Akrem belhaj Yahya et Mohamed rahmouni


Prolonge la mini-banque TCP du TP3 (V0) : un virement enregistré reste correct après un arrêt du serveur.

## Installation
JDK 17 ou plus récent, aucune bibliothèque externe : `javac -encoding UTF-8 *.java`

## Lancement
    java ServerV0                           # ou : java ServerV0 --crash-after-commit
    java Client "TX|TX_2026_001|A|B|30"    # second terminal
    java Client "BAL|A"
    java Controller

Démonstration complète (Linux, macOS ou Git Bash) : `bash tests/demo.sh` (efface `logs`).

## Fichiers
- `Protocol.java` : format des requêtes du TP (port 6200).
- `Ledger.java` : comptes, unicité, journal et reprise.
- `ServerV0.java` : connexions TCP.
- `Client.java` : envois et historique `logs/history.log`.
- `Controller.java` : vérification indépendante.
- `accounts.txt` : soldes initiaux.

## Points d'arrêt et règle de reprise
Au démarrage, le serveur repart de `accounts.txt` et rejoue les lignes complètes de `logs/journal.log`.

| Arrêt | Effet de la relance |
|---|---|
| Avant l'écriture | Le virement est exécuté |
| Pendant l'écriture (ligne sans LF) | La ligne est retirée, le virement est exécuté |
| Après `force`, avant la réponse | La réponse enregistrée est rendue, sans second débit |

La démonstration déclenche le troisième cas.
Même identifiant et même contenu : résultat enregistré. Contenu différent : `ERR|ID_COLLISION`.
Un virement refusé n'est pas enregistré : relancé plus tard, il est réévalué.

## Limites
Pas d'authentification ni de chiffrement (version V0 du TP).

## Aide extérieure
## Aide extérieure
Code, tests et README produits avec l'aide d'une IA (Claude).
Une IA (Claude) a aussi aidé à tester le projet, à le configurer
dans Eclipse et à préparer la vidéo.
Base : énoncé du TP3 (A. E. Kharrat).
