#!/bin/bash
# Terminal 2 : serveur
cd "$(dirname "$0")"
java -Dfile.encoding=UTF-8 -cp out tn.isi.banque.corba.server.BankServer -ORBInitialPort 1050 -ORBInitialHost localhost
