#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

# Build da imagem (contexto: raiz)
docker build -t rewrite-grails-poc -f poc/Dockerfile .

# Execução: monta o sample-app local para ver os arquivos alterados
docker run --rm -it -v "$(pwd)/sample-app:/workspace/sample-app" rewrite-grails-poc