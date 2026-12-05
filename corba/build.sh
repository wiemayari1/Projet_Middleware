#!/bin/bash
# Compile la version CORBA (nécessite un JDK 8 : idlj, orbd et org.omg.* sont inclus)
set -e
cd "$(dirname "$0")"
rm -rf gen out && mkdir -p gen out
idlj -fall -td gen idl/Bank.idl
javac -encoding UTF-8 -d out $(find gen src -name '*.java')
echo "Compilation CORBA terminée -> dossier out/"
