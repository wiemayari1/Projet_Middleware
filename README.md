# Application bancaire répartie — CORBA et Java RMI

Mini-projet du module **Architecture Client-Serveur et Programmation Middleware** (2ème année Ingénieur, ISI).

Le projet propose deux implémentations Java d'une même application de gestion bancaire afin de comparer les mécanismes de communication, de nommage et de gestion d'objets distants des deux middlewares (**CORBA** et **Java RMI**).

## Fonctionnalités

- Création et recherche de comptes bancaires (avec retour d'une référence distante propre à chaque compte).
- Consultation de tous les comptes et consultation d'un solde.
- Dépôt, retrait et virement entre deux comptes (via le service bancaire ou directement via la référence distante du compte).
- Vérification des règles métier (unicité de l'identifiant, montants strictement positifs et finis, solde suffisant, comptes distincts).
- Gestion des accès concurrents côté serveur (`synchronized`).

Les données sont conservées en mémoire : aucune base de données ni interface graphique n'est requise.

## Organisation du projet

```text
Projet_Middleware/
├── corba/
│   ├── idl/Bank.idl                # Contrat IDL (Banque::Compte et Banque::BankService)
│   ├── src/main/java/tn/isi/banque/corba/
│   │   ├── client/BankClient.java  # Client interactif CORBA
│   │   ├── server/                 # BankServer, BankServiceImpl, CompteServant
│   │   └── test/BankTest.java      # Tests automatisés (T01-T12, TC1, TC2)
│   ├── build.sh                    # Compilation IDL (idlj) + sources Java
│   ├── run-orbd.sh                 # Lancement du Naming Service (port 1050)
│   ├── run-server.sh               # Lancement du serveur CORBA
│   ├── run-client.sh               # Lancement du client interactif
│   ├── run-tests.sh                # Lancement de la suite de tests automatiques
│   └── README.md                   # Commandes détaillées (Bash & PowerShell)
├── rmi/
│   ├── pom.xml
│   └── src/main/java/tn/isi/banque/
│       ├── client/BankClient.java  # Client interactif RMI
│       ├── model/                  # BankAccount, BankAccountRemote
│       ├── server/BankServer.java  # Enregistrement dans le RMI Registry (port 1099)
│       ├── service/                # BankService, BankServiceImpl
│       └── test/BankTest.java      # Tests automatisés (T01-T12, TC1, TC2)
├── uml/                            # Diagrammes de classes et de séquence (.puml et .png)
├── tests/
│   ├── scenarios.md                # Cahier de tests fonctionnels et concurrents
│   └── captures/                   # Captures d'écran d'exécution pour le rapport
└── rapport/
    ├── Rapport_Synthese.docx       # Rapport d'analyse, conception, UML et comparaison
    ├── Code_Source.docx            # Code source complet des deux versions
    └── plan-rapport.md             # Structure du rapport
```

> Les dossiers de compilation (`corba/gen`, `corba/out`, `rmi/target`) sont générés lors du build.

## Prérequis

| Version | Prérequis |
|---|---|
| **Java RMI** | JDK 11 ou supérieur (JDK 8 également compatible), Maven 3.8+ |
| **CORBA** | **JDK 8 obligatoire** (fournit `idlj`, `orbd` et les packages `org.omg.*`) |
| **Scripts `.sh`** | Bash, Git Bash ou WSL |

Vérifier l'environnement dans le terminal :
```bash
java -version
mvn -version
idlj -version   # Pour CORBA (JDK 8)
```

## Exécution de Java RMI

Depuis la racine du projet :

```bash
cd rmi
mvn clean package
```

**Terminal 1 — Démarrer le serveur RMI :**
```bash
mvn exec:java -Dexec.mainClass="tn.isi.banque.server.BankServer"
```

**Terminal 2 — Lancer le client interactif :**
```bash
mvn exec:java -Dexec.mainClass="tn.isi.banque.client.BankClient"
```

*Alternative sans Maven (depuis `rmi/`) :*
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")
java -cp out tn.isi.banque.server.BankServer
java -cp out tn.isi.banque.client.BankClient
```

## Exécution de CORBA

> **Attention :** cette version repose sur l'API CORBA native du **JDK 8**. Elle ne compile pas avec un JDK 11, 17 ou 21 standard.

Depuis un terminal Bash :
```bash
cd corba
./build.sh
```

Ouvrir ensuite **trois terminaux** positionnés dans `corba/` et respecter l'ordre de démarrage suivant :

1. **Terminal 1 — Naming Service (`orbd`) :**
   ```bash
   ./run-orbd.sh
   ```
2. **Terminal 2 — Serveur bancaire :**
   ```bash
   ./run-server.sh
   ```
3. **Terminal 3 — Client interactif :**
   ```bash
   ./run-client.sh
   ```

*(Les commandes équivalentes sous PowerShell sont disponibles dans `corba/README.md`.)*

## Choix de conception

- **Comparaison des middlewares :** CORBA s'appuie sur un contrat abstrait `Bank.idl` indépendant du langage et un service de nommage externe (`orbd`), tandis que Java RMI exploite directement des interfaces Java (`Remote`) et la sérialisation native JVM avec un registre intégré (`LocateRegistry`).
- **Références distantes par compte :** conformément au sujet, la création et la recherche d'un compte retournent une référence distante propre au compte (`BankAccountRemote` exporté via `UnicastRemoteObject` en RMI ; servant `ComptePOA` enregistré auprès du POA en CORBA). Le client peut agir soit via le service bancaire global (menus 4 à 7), soit directement sur la référence distante du compte (menu 8).
- **Synchronisation :** toutes les opérations de modification côté serveur (`BankServiceImpl` et les comptes/servants individuels) sont déclarées `synchronized`. Un virement exécute le débit et le crédit dans un même bloc synchronisé afin de garantir l'atomicité de la transaction et la conservation de la masse monétaire en accès concurrent.

## Tests fonctionnels et concurrence (partie facultative)

Le cahier complet des scénarios est détaillé dans `tests/scenarios.md`. Au démarrage, chaque serveur initialise deux comptes de démonstration : **`C001`** (Ali, solde `1000.0`) et **`C002`** (Sana, solde `500.0`).

### 1. Menu du client interactif (tests manuels T01 à T13)

```text
1. Créer un compte             5. Déposer
2. Rechercher un compte        6. Retirer
3. Afficher tous les comptes   7. Effectuer un virement
4. Consulter un solde          8. Opérer sur référence compte
0. Quitter
```

### 2. Exécution des tests automatisés (T01–T12 + Concurrence TC1 & TC2)

La classe `BankTest` (présente dans les deux projets) valide automatiquement les scénarios fonctionnels **T01 à T12** ainsi que deux tests de charge multi-threads :
- **TC1 (Dépôts concurrents)** : 10 threads effectuent simultanément 100 dépôts de `1` sur `C003` (créé à `250`) $\rightarrow$ solde final attendu : `1250.0`.
- **TC2 (Virements croisés concurrents)** : 10 threads effectuent simultanément 50 virements de `1` dans les deux sens entre `C001` et `C002` $\rightarrow$ la somme des deux soldes reste strictement identique.

> **Important :** redémarrer impérativement le serveur bancaire avant chaque exécution de `BankTest` afin de restaurer l'état initial (`C001 = 1000`, `C002 = 500`, `C003` absent).

**Lancer `BankTest` sur Java RMI (depuis `rmi/`, serveur fraîchement démarré) :**
```bash
mvn exec:java -Dexec.mainClass="tn.isi.banque.test.BankTest"
# Ou sans Maven :
java -cp out tn.isi.banque.test.BankTest
```

**Lancer `BankTest` sur CORBA (depuis `corba/`, avec `orbd` et le serveur fraîchement démarré) :**
```bash
./run-tests.sh
```

Le programme affiche `[OK]` ou `[KO]` pour chaque scénario et termine sur le bilan `Résultat : 14 OK, 0 KO`.

### 3. Test de concurrence multi-clients (TC3)

#### Option A — Avec plusieurs terminaux
1. Démarrer le serveur (et `orbd` pour CORBA).
2. Ouvrir **2 ou 3 terminaux clients** simultanément (`BankClient` en RMI ou `./run-client.sh` en CORBA).
3. Lancer en parallèle des dépôts, retraits et virements sur les mêmes comptes (`C001` et `C002`).
4. Utiliser le menu `3` (*Afficher tous les comptes*) pour vérifier l'absence de blocage et la cohérence exacte des soldes finaux.

#### Option B — Depuis un seul terminal Unix/Bash (lancement parallèle avec `&` et `wait`)
Sous Linux / Bash / Git Bash / WSL, il est possible de simuler plusieurs clients qui envoient des opérations simultanément au serveur depuis **un seul terminal** en redirigeant les choix du menu via `printf` et en lançant chaque processus en arrière-plan (`&`) :

**Exemple en Java RMI (4 clients déposent simultanément `50` sur `C001` — depuis `rmi/`, serveur démarré) :**
```bash
for i in 1 2 3 4; do
  (printf "5\nC001\n50\n0\n" | java -cp target/classes tn.isi.banque.client.BankClient) > /tmp/rmi_client_$i.log 2>&1 &
done
wait
echo "Tous les clients RMI ont terminé."
# Vérifier le solde final (1000 + 4*50 = 1200) :
printf "4\nC001\n0\n" | java -cp target/classes tn.isi.banque.client.BankClient
```
*(Remplacer `target/classes` par `out` si compilé avec `javac`.)*

**Exemple en CORBA (4 clients déposent simultanément `50` sur `C001` — depuis `corba/`, avec `orbd` et serveur démarrés) :**
```bash
for i in 1 2 3 4; do
  (printf "5\nC001\n50\n0\n" | ./run-client.sh) > /tmp/corba_client_$i.log 2>&1 &
done
wait
echo "Tous les clients CORBA ont terminé."
# Vérifier le solde final (1000 + 4*50 = 1200) :
printf "4\nC001\n0\n" | ./run-client.sh
```

> **Astuce :** il est également possible de lancer plusieurs instances de `BankTest` en parallèle via la même boucle `for ... & done; wait` pour soumettre le serveur à une forte charge multi-processus.

### 4. Captures d'écran attendues (`tests/captures/`)

- `rmi-client.png` : menu RMI et exécution d'opérations (dont référence distante).
- `rmi-tests.png` : exécution complète de `BankTest` RMI (`14 OK, 0 KO`, incluant TC1 et TC2).
- `corba-client.png` : menu CORBA et exécution d'opérations.
- `corba-tests.png` : exécution complète de `./run-tests.sh` CORBA (`14 OK, 0 KO`, incluant TC1 et TC2).
- `concurrence.png` : démonstration multi-clients en parallèle (TC3) ou bilan TC1/TC2.