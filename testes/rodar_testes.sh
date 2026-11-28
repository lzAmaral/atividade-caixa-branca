#!/usr/bin/env bash
# Compila e executa a matriz de testes (JUnit 5) contra original/ e revisado/.
# Uso, na raiz do repositório:  bash testes/rodar_testes.sh
#
# - Nada é compilado nem executado dentro do repositório: tudo vai para uma pasta temporária,
#   apagada no fim. O original grava "estoque.csv" e "movimentacoes.txt" no diretório atual,
#   por isso a JVM dele é iniciada dentro dessa pasta temporária.
# - A saída de cada execução fica em evidencias/etapa3_testes_<alvo>.txt.
# - Falhas no original são esperadas: elas demonstram os defeitos (README, seção 7).
set -u

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
JUNIT="$RAIZ/ferramentas/junit-platform-console-standalone.jar"
if [ ! -f "$JUNIT" ]; then
  echo "Falta $JUNIT. Veja o README, seção 2 (download do JUnit 5)." >&2
  exit 2
fi

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

for alvo in original revisado; do
  saida="$RAIZ/evidencias/etapa3_testes_${alvo}.txt"
  classes="$TMP/$alvo/classes"
  trabalho="$TMP/$alvo/trabalho"
  mkdir -p "$classes" "$trabalho"

  {
    echo "Alvo: $alvo/   Execução: $(date '+%d/%m/%Y %H:%M')"
    java -version 2>&1 | head -n 1
    echo "JUnit: junit-platform-console-standalone 1.10.2"
    echo
  } > "$saida"

  if ! javac -encoding UTF-8 -d "$classes" -cp "$JUNIT" \
        "$RAIZ/$alvo"/*.java "$RAIZ/testes/$alvo"/*.java >> "$saida" 2>&1; then
    echo "== $alvo: FALHA DE COMPILAÇÃO (detalhes em $saida)"
    continue
  fi

  ( cd "$trabalho" && java -Dteste.isolado=true -jar "$JUNIT" execute \
      --class-path "$classes" --scan-class-path \
      --details=tree --disable-banner --disable-ansi-colors ) >> "$saida" 2>&1
  codigo=$?

  echo "== $alvo: JUnit terminou com código $codigo (0 = todos passaram) -> evidencias/etapa3_testes_${alvo}.txt"
  grep -E "tests (successful|failed|skipped|found)" "$saida"
  echo
done
