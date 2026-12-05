# Application bancaire répartie — CORBA et Java RMI

Mini-projet du module **Architecture Client-Serveur et Programmation Middleware** (2ème année Ingénieur, ISI).

Ce projet propose deux implémentations Java d'une même application de gestion bancaire afin de comparer les mécanismes de communication, de nommage et de gestion des objets distants de deux middlewares : **CORBA** et **Java RMI**.

## 1. Fonctionnalités

- Création et recherche de comptes bancaires avec retour d'une référence distante propre à chaque compte.
- Consultation de tous les comptes et consultation d'un solde.
- Dépôt, retrait et virement entre deux comptes.
- Opérations possibles via le service bancaire ou directement via la référence distante du compte.
- Vérification des règles métier : unicité de l'identifiant, montants strictement positifs et finis, solde suffisant et comptes distincts.
- Gestion des accès concurrents côté serveur grâce à la synchronisation Java (`synchronized`).

Les données sont conservées en mémoire. Aucune base de données ni interface graphique n'est nécessaire.

## 2. Organisation du projet

```text
Projet_Middleware/
├── corba/
│   ├── idl/
│   │   └── Bank.idl
│   ├── src/main/java/tn/isi/banque/corba/
│   │   ├── client/
│   │   │   └── BankClient.java
│   │   ├── server/
│   │   │   ├── BankServer.java
│   │   │   ├── BankServiceImpl.java
│   │   │   └── CompteServant.java
│   │   └── test/
│   │       └── BankTest.java
│   ├── build.sh
│   ├── run-orbd.sh
│   ├── run-server.sh
│   ├── run-client.sh
│   ├── run-tests.sh
│   └── README.md
│
├── rmi/
│   ├── pom.xml
│   └── src/main/java/tn/isi/banque/
│       ├── client/
│       │   └── BankClient.java
│       ├── model/
│       │   ├── BankAccount.java
│       │   └── BankAccountRemote.java
│       ├── server/
│       │   └── BankServer.java
│       ├── service/
│       │   ├── BankService.java
│       │   └── BankServiceImpl.java
│       └── test/
│           └── BankTest.java
│
├── .gitignore
└── README.md
```

Les fichiers générés lors de la compilation (`corba/gen`, `corba/out`, `rmi/target`) ne sont pas des sources à modifier manuellement.

## 3. Prérequis

| Technologie | Prérequis |
|---|---|
| Java RMI | JDK 11 ou supérieur (JDK 8 également compatible) |
| Maven | Maven 3.8 ou supérieur |
| CORBA | JDK 8 obligatoire pour l'API CORBA native |
| Scripts `.sh` | Bash, Git Bash ou WSL |

**Attention :** la version CORBA utilise les packages `org.omg.*`, ainsi que les outils `idlj` et `orbd` fournis par le JDK 8. Elle ne fonctionne pas avec un JDK 11, 17 ou 21 standard.

Vérification de l'environnement :

```bash
java -version
mvn -version
idlj -version
```

## 4. Exécution de Java RMI

Depuis la racine du projet :

```bash
cd rmi
mvn clean package
```

**Terminal 1 — Démarrer le serveur :**

```bash
mvn exec:java -Dexec.mainClass="tn.isi.banque.server.BankServer"
```

**Terminal 2 — Lancer le client interactif :**

```bash
mvn exec:java -Dexec.mainClass="tn.isi.banque.client.BankClient"
```

### Alternative sans Maven

Depuis le dossier `rmi/` :

```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")
```

Puis lancer le serveur et le client dans deux terminaux :

```bash
java -cp out tn.isi.banque.server.BankServer
```

```bash
java -cp out tn.isi.banque.client.BankClient
```

## 5. Exécution de CORBA

Depuis un terminal Bash, avec le JDK 8 configuré :

```bash
cd corba
./build.sh
```

Ouvrir ensuite trois terminaux positionnés dans `corba/`.

**Terminal 1 — Démarrer le service de nommage :**

```bash
./run-orbd.sh
```

**Terminal 2 — Démarrer le serveur bancaire :**

```bash
./run-server.sh
```

**Terminal 3 — Lancer le client interactif :**

```bash
./run-client.sh
```

Les commandes équivalentes sous PowerShell sont détaillées dans `corba/README.md`.

## 6. Choix de conception et synchronisation

### Comparaison des middlewares

- **CORBA :** utilise un contrat abstrait défini dans `Bank.idl`, indépendant du langage, ainsi qu'un service de nommage externe (`orbd`).
- **Java RMI :** utilise des interfaces Java (`Remote`), la sérialisation native de Java et un registre RMI (`LocateRegistry`).

### Références distantes par compte

La création et la recherche d'un compte retournent une référence distante propre à chaque compte :

- En RMI, chaque compte est exposé par une interface distante `BankAccountRemote`, avec une implémentation exportée via `UnicastRemoteObject`.
- En CORBA, chaque compte est représenté par un servant `CompteServant` associé à une référence distante CORBA.

Le client peut effectuer les opérations via le service bancaire global ou directement via la référence distante du compte.

### Gestion de la concurrence et synchronisation des virements

Les méthodes qui modifient les soldes sont synchronisées afin de protéger les données partagées contre les accès concurrents.

Pour effectuer un virement, le serveur applique la stratégie suivante :

1. Il récupère les deux comptes concernés.
2. Il détermine un ordre de verrouillage stable selon les identifiants des comptes.
3. Il verrouille successivement les deux comptes avec `synchronized(first)` puis `synchronized(second)`.
4. Il vérifie le solde disponible.
5. Il effectue le débit du compte source puis le crédit du compte destinataire, tout en conservant les deux verrous.

Le même ordre de verrouillage est appliqué à tous les virements afin d'éviter les interblocages (*deadlocks*).

Les opérations directes sur les références distantes des comptes utilisent également la synchronisation des objets concernés. Ainsi, elles ne peuvent pas modifier un compte pendant qu'un virement détient son verrou.

Cette stratégie garantit la cohérence des soldes face aux accès concurrents dans le fonctionnement normal de l'application. Elle ne constitue toutefois pas une transaction ACID avec persistance et récupération après panne, puisque les données sont conservées uniquement en mémoire.

## 7. Tests fonctionnels et tests de concurrence

Au démarrage, chaque serveur initialise deux comptes de démonstration :

- `C001` : Ali, solde initial de `1000.0`.
- `C002` : Sana, solde initial de `500.0`.

### Menu du client interactif

```text
1. Créer un compte             5. Déposer
2. Rechercher un compte        6. Retirer
3. Afficher tous les comptes   7. Effectuer un virement
4. Consulter un solde          8. Opérer sur référence compte
0. Quitter
```

Les scénarios fonctionnels T01 à T12 sont également vérifiés automatiquement par la classe `BankTest`.

### Tests automatisés

La classe `BankTest`, présente dans les deux implémentations, exécute **12 tests fonctionnels et 3 tests de concurrence**, soit 15 tests automatisés.

- **T01 à T12 — Tests fonctionnels :** vérification des opérations bancaires, des règles métier et des cas d'erreur.
- **TC1 — Dépôts concurrents :** 10 threads effectuent chacun 100 dépôts de `1` sur le compte `C003`, initialisé à `250`. Le solde final attendu est `1250.0`.
- **TC2 — Virements croisés concurrents :** 10 threads effectuent chacun 50 virements de `1` dans les deux sens entre `C001` et `C002`. La somme des deux soldes doit rester constante.
- **TC3 — Virement et retrait concurrents :** vérification de la cohérence des soldes lorsqu'un virement et un retrait direct sur un compte sont exécutés simultanément. Le scénario est répété sur 100 essais.

### Exécution des tests RMI

Depuis le dossier `rmi/`, avec le serveur fraîchement démarré :

```bash
mvn exec:java -Dexec.mainClass="tn.isi.banque.test.BankTest"
```

### Exécution des tests CORBA

Depuis le dossier `corba/`, après le démarrage de `orbd` et du serveur bancaire :

```bash
./run-tests.sh
```

**Important :** redémarrer le serveur bancaire avant chaque exécution de `BankTest` afin de restaurer l'état initial des comptes.

Le programme affiche `[OK]` ou `[KO]` pour chaque scénario et termine sur le bilan attendu :

```text
Résultat : 15 OK, 0 KO
```

### Tests manuels complémentaires

Le client interactif permet également de tester manuellement les opérations et les entrées invalides, notamment les montants non numériques.

Ces vérifications complémentaires ne sont pas incluses dans le décompte des 15 tests automatisés.

## 8. Conclusion

Ce projet permet de mettre en pratique les concepts de communication distribuée à travers deux technologies middleware : Java RMI et CORBA.

Les deux implémentations proposent les mêmes fonctionnalités bancaires, utilisent des références distantes propres aux comptes et prennent en charge les accès concurrents grâce à des mécanismes de synchronisation adaptés.

La réalisation et les tests permettent ainsi de comparer les deux approches et de mettre en évidence leurs différences en matière de communication, de nommage et de gestion des objets distants.
