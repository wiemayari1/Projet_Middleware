#!/bin/bash
# Terminal 3 : client interactif
cd "$(dirname "$0")"
java -Dfile.encoding=UTF-8 -cp out tn.isi.banque.corba.client.BankClient -ORBInitialPort 1050 -ORBInitialHost localhost
