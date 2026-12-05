# Version CORBA

## Prérequis
- JDK 8 obligatoire : il fournit `idlj`, `orbd` et les packages `org.omg.*`.
- Un terminal Bash (Linux, macOS, WSL ou Git Bash sous Windows).

Les versions Java 11 et suivantes ne contiennent plus l'implémentation CORBA utilisée par ce projet.

## Compilation
Depuis ce dossier (`corba/`) :

```bash
./build.sh
```

Le script génère les classes Java à partir de `idl/Bank.idl` dans `gen/`, puis compile les sources dans `out/`.
Les dossiers `gen/` et `out/` sont des résultats de compilation : ils sont recréés automatiquement et ne font pas partie du code source à maintenir.

## Démarrage (trois terminaux)
Respecter cet ordre :

**Terminal 1 — service de noms**
```bash
./run-orbd.sh
```

**Terminal 2 — serveur bancaire**
```bash
./run-server.sh
```

**Terminal 3 — client interactif**
```bash
./run-client.sh
```

Pour arrêter : quitter le client avec `0`, puis arrêter le serveur et `orbd` avec `Ctrl+C`.

## Tests automatiques
Avec un serveur fraîchement redémarré, lancer dans un troisième terminal :

```bash
./run-tests.sh
```

Le programme vérifie T01 à T12 ainsi que TC1 et TC2. Le test attend les comptes initiaux `C001` (Ali, 1000) et `C002` (Sana, 500). Il faut donc redémarrer le serveur avant une nouvelle exécution complète des tests.

T13 (saisie non numérique) et TC3 (plusieurs clients interactifs) se vérifient manuellement ; voir `../tests/scenarios.md`.

## Sous Windows
Utiliser Git Bash ou WSL pour exécuter les scripts `.sh`. Avec PowerShell et un JDK 8 configuré dans `PATH`, les commandes équivalentes sont :

```powershell
New-Item -ItemType Directory -Force gen, out
idlj -fall -td gen idl/Bank.idl
$files = Get-ChildItem gen, src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
```

Puis, dans trois fenêtres PowerShell distinctes :

```powershell
orbd -ORBInitialPort 1050
java -Dfile.encoding=UTF-8 -cp out tn.isi.banque.corba.server.BankServer -ORBInitialPort 1050 -ORBInitialHost localhost
java -Dfile.encoding=UTF-8 -cp out tn.isi.banque.corba.client.BankClient -ORBInitialPort 1050 -ORBInitialHost localhost
```

Pour les tests automatiques, remplacer la dernière commande par :
```powershell
java -Dfile.encoding=UTF-8 -cp out tn.isi.banque.corba.test.BankTest -ORBInitialPort 1050 -ORBInitialHost localhost
```
