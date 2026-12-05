#!/bin/bash
# Terminal 3 : tests automatiques (serveur fraîchement redémarré)
cd "$(dirname "$0")"
java -Dfile.encoding=UTF-8 -cp out tn.isi.banque.corba.test.BankTest -ORBInitialPort 1050 -ORBInitialHost localhost
