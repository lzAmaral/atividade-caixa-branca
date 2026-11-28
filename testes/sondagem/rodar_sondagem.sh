#!/usr/bin/env bash
# Etapa 1: compila o código ORIGINAL (sem alteração) junto com a sondagem e executa
# em um diretório temporário vazio. A saída é salva em evidencias/.
# Uso (na raiz do repositório):  bash testes/sondagem/rodar_sondagem.sh
set -euo pipefail

RAIZ="$(cd "$(dirname "$0")/../.." && pwd)"
TMP="$(mktemp -d)"
SAIDA="$RAIZ/evidencias/etapa1_sondagem_original.txt"

javac -encoding UTF-8 -d "$TMP" \
  "$RAIZ/original/EstoqueArquivo.java" \
  "$RAIZ/testes/sondagem/SondagemOriginal.java"

{
  echo "# Sondagem do código original (Etapa 1)"
  echo "# Data: $(date '+%d/%m/%Y %H:%M')"
  echo "# Java: $(java -version 2>&1 | head -1)"
  echo "# Diretório de execução: temporário e vazio (o original usa caminhos relativos fixos)"
  echo
  (cd "$TMP" && java -cp "$TMP" SondagemOriginal)
} | tee "$SAIDA"

rm -rf "$TMP"
echo
echo "Saída salva em: evidencias/etapa1_sondagem_original.txt"
