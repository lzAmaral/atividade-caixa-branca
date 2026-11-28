#!/usr/bin/env bash
# Executa a versão CORRIGIDA (revisado/) num exemplo real, sem JUnit.
# Uso, na raiz do repositório:  bash testes/demo/rodar_demo.sh
#
# Cria uma pasta temporária com um estoque.csv de exemplo (P01 = 10, P02 = 5), compila
# revisado/ + a demonstração e executa lá dentro. A saída fica em evidencias/etapa3_demo_revisado.txt.
set -euo pipefail

RAIZ="$(cd "$(dirname "$0")/../.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
SAIDA="$RAIZ/evidencias/etapa3_demo_revisado.txt"

mkdir -p "$TMP/classes" "$TMP/trabalho"
javac -encoding UTF-8 -d "$TMP/classes" "$RAIZ"/revisado/*.java "$RAIZ/testes/demo/DemoRevisado.java"
printf 'P01;10\nP02;5\n' > "$TMP/trabalho/estoque.csv"

{
  echo "# Demonstração da versão revisada"
  echo "# Data: $(date '+%d/%m/%Y %H:%M')"
  echo "# Java: $(java -version 2>&1 | head -1)"
  (cd "$TMP/trabalho" && java -cp "$TMP/classes" DemoRevisado)
} | tee "$SAIDA"

echo
echo "Saída salva em: evidencias/etapa3_demo_revisado.txt"
