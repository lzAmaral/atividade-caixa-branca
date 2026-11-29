# Teste de Caixa Branca e Revisão de Código-Fonte: Cenário 2 (Estoque por arquivo CSV)

> Atividade individual da disciplina UX/UI e Testes de Software: análise estática, grafo de fluxo de controle, complexidade ciclomática, caminhos básicos, testes e refatoração de um código Java legado.

**Indicação de entrega:** a [seção 2](#2-como-executar-o-projeto-indicação-de-entrega) explica como eu rodei o projeto, o passo a passo para executar a versão corrigida e os testes, e se copiei algo. Na [seção 11](#11-como-fiz-o-trabalho-reprodução-e-autoria) conto como fiz cada etapa e quais ferramentas usei.

## 1. Identificação

**Aluno:** Luiz Gustavo de Campos Amaral
**RA:** 251676
**Curso:** Análise e Desenvolvimento de Sistemas
**Disciplina:** UX/UI e Testes de Software (AS406TSN1)
**Professor:** Daniel Ohata
**Semestre:** 2026.2
**Cenário atribuído:** 2: estoque por arquivo CSV (`EstoqueArquivo`)
**Métodos analisados:** `consultarQuantidade(String)` e `registrarSaida(String, int)`. O `getUltimaMovimentacao()` é um getter e não exige grafo (item 3.2).

### 1.1 O código-base

A classe `EstoqueArquivo` lê o saldo de um produto em `estoque.csv` (formato `codigo;quantidade`) e registra saídas em `movimentacoes.txt`. `registrarSaida` usa `consultarQuantidade` para decidir se a saída é permitida. A cópia sem nenhuma alteração está em [`original/EstoqueArquivo.java`](original/EstoqueArquivo.java). Todas as referências `Lxx` deste relatório usam a numeração desse arquivo.

### 1.2 Estrutura do repositório

```text
atividade-caixa-branca/
├── original/                 # código-base sem alterações
├── revisado/                 # código revisado: EstoqueArquivo + EstoqueException + ProdutoNaoEncontradoException
├── testes/
│   ├── sondagem/             # execução do original usada como evidência na Etapa 1
│   ├── original/             # matriz CT01-CT27 em JUnit 5, executada contra o original
│   ├── revisado/             # a mesma matriz, executada contra o revisado
│   ├── demo/                 # executa a versão corrigida num exemplo, sem JUnit
│   └── rodar_testes.sh       # compila e executa as duas suítes, grava as evidências
├── diagramas/                # fontes PlantUML (.puml) e imagens (.png) dos grafos
│   └── verificacao/          # scripts: conferência dos grafos e contagem de decisões (V(G) antes × depois)
├── evidencias/               # saídas de terminal das execuções
├── PLANO_DE_TESTE.xlsx       # somente a aba CAIXA BRANCA (ESTÁTICO) preenchida
└── README.md
```

---

## 2. Como executar o projeto (indicação de entrega)

Esta seção responde ao item 5(c) do enunciado: como eu rodei o projeto, o passo a passo para executar a versão corrigida e os testes, e se copiei algo.

### 2.1 Como eu rodei

- **Máquina:** macOS, pelo terminal (zsh). Não usei IDE, Maven nem Gradle.
- **Java:** JDK 17.0.16 (`java -version`). Compilo com `javac` e executo com `java`.
- **Python 3:** só para os dois scripts de conferência dos grafos e do V(G); usam apenas a biblioteca padrão.
- **Ferramentas baixadas:** JUnit 5 (console standalone 1.10.2) para os testes e PlantUML 1.2024.7 para as imagens dos grafos. Os dois `.jar` vêm do Maven Central e ficam em `ferramentas/`, que não vai para o Git.
- Cada etapa tem um script `.sh` no repositório que compila e executa tudo numa **pasta temporária**, apagada no fim, e grava a saída em `evidencias/`. Assim o resultado não depende de arquivos que estejam na minha máquina.

### 2.2 Passo a passo

Todos os comandos são executados a partir da raiz do repositório.

**1. Baixar o repositório e conferir o Java (17 ou superior):**

```bash
git clone https://github.com/lzAmaral/atividade-caixa-branca.git
cd atividade-caixa-branca
java -version
```

**2. Baixar as duas ferramentas e conferir o SHA-1** (os valores esperados são os publicados no Maven Central):

```bash
mkdir -p ferramentas
curl -fsSL -o ferramentas/junit-platform-console-standalone.jar \
  https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
curl -fsSL -o ferramentas/plantuml.jar \
  https://repo1.maven.org/maven2/net/sourceforge/plantuml/plantuml/1.2024.7/plantuml-1.2024.7.jar
shasum -a 1 ferramentas/*.jar
# 552303cce67dc3485ded393d744c0f6b5cae355b  junit-platform-console-standalone.jar
# cb57b315d96413d55622edaa8c4b234e2ebf4b1f  plantuml.jar
```

**3. Executar a versão corrigida** (não precisa do JUnit):

```bash
bash testes/demo/rodar_demo.sh
```

O script cria um `estoque.csv` de exemplo (`P01;10` e `P02;5`) numa pasta temporária e chama os métodos do `revisado/`. Saída esperada (também em [`evidencias/etapa3_demo_revisado.txt`](evidencias/etapa3_demo_revisado.txt)):

```text
consultarQuantidade("P01")                              -> 10
registrarSaida("P01", 3)        fluxo básico            -> true
getUltimaMovimentacao()                                 -> P01

--- Arquivos depois da saída
estoque.csv:       P01;7\nP02;5\n
movimentacoes.txt: P01;3\n

registrarSaida("P01", 10)       saldo insuficiente      -> false
consultarQuantidade("XYZ")      produto inexistente     -> ProdutoNaoEncontradoException: Produto não encontrado no estoque: XYZ
registrarSaida("P01", -5)       quantidade inválida     -> IllegalArgumentException: quantidade deve ser maior que zero: -5
consultarQuantidade("P01")                              -> 7
```

**4. Executar os testes** (a mesma matriz CT01-CT27 contra o original e contra o revisado):

```bash
bash testes/rodar_testes.sh
```

Saída esperada:

```text
== original: JUnit terminou com código 1   -> 27 encontrados, 7 passaram, 18 falharam, 2 ignorados
== revisado: JUnit terminou com código 0   -> 27 encontrados, 27 passaram
```

As falhas no original são **esperadas**: cada uma demonstra um defeito (seção 7.2). O resultado de cada caso, com o valor observado, fica em [`evidencias/etapa3_testes_original.txt`](evidencias/etapa3_testes_original.txt) e [`evidencias/etapa3_testes_revisado.txt`](evidencias/etapa3_testes_revisado.txt).

**5. (Opcional) Refazer as outras evidências:**

| O que | Comando | Saída gerada |
|---|---|---|
| Executar o original nas 21 situações da análise estática (Etapa 1) | `bash testes/sondagem/rodar_sondagem.sh` | `evidencias/etapa1_sondagem_original.txt` |
| Conferir N, E, V(G), decisões e independência dos caminhos (Etapa 2) | `python3 diagramas/verificacao/verificar_grafos.py` | `evidencias/etapa2_verificacao_grafos.txt` |
| Gerar as imagens dos grafos (Etapa 2) | `java -jar ferramentas/plantuml.jar -tpng diagramas/*.puml` | `diagramas/*.png` |
| Medir o V(G) antes × depois (Etapa 3) | `python3 diagramas/verificacao/contar_decisoes.py original/EstoqueArquivo.java revisado/EstoqueArquivo.java` | `evidencias/etapa3_vg_antes_depois.txt` |

Fora as datas e os tempos de execução, as saídas devem ser iguais às versionadas. Antes da entrega, executei esses passos num clone limpo do repositório e conferi isso.

### 2.3 Copiei algo?

| O quê | Copiado? |
|---|---|
| `original/EstoqueArquivo.java` | **Sim**, do professor: é o código-base do Cenário 2, transcrito da imagem do enunciado **sem nenhuma alteração**. |
| `PLANO_DE_TESTE.xlsx` | **Modelo do professor.** Preenchi só a aba `CAIXA BRANCA (ESTÁTICO)`; as outras abas estão como vieram. |
| Estrutura do README | Segui o README de exemplo do professor como modelo de seções; o conteúdo é meu. |
| `revisado/`, `testes/`, scripts e diagramas | **Não copiei de nenhuma fonte.** Fiz neste trabalho e conferi cada parte executando. As ferramentas que usei estão na seção 11.3. |
| JUnit 5 e PlantUML | São ferramentas baixadas do Maven Central e usadas sem alteração; não estão no repositório. |

---

## 3. Análise estática (Etapa 1)

A análise completa está na aba **CAIXA BRANCA (ESTÁTICO)** de [`PLANO_DE_TESTE.xlsx`](PLANO_DE_TESTE.xlsx).

- **Como a aba está organizada:**
  - Ela tem 19 itens e mantém as 5 colunas do modelo (ID, ITEM, STATUS, ARTEFATO COM ERRO, CORREÇÕES).
  - Acrescentei à direita as colunas pedidas no enunciado: descrição, categoria, severidade, justificativa da severidade e risco.
  - Cada item é uma pergunta em que **SIM = conforme** (linha azul) e **NÃO = não conforme** (linha vermelha).
- **Como verifiquei:** sempre que o comportamento podia ser executado, rodei o código **original sem alteração** e citei a execução (S1 a S21). A saída está em [`evidencias/etapa1_sondagem_original.txt`](evidencias/etapa1_sondagem_original.txt) e pode ser reproduzida com `bash testes/sondagem/rodar_sondagem.sh`.

| Severidade | Qtd. | Itens |
|---|---|---|
| Crítica | 2 | 12 (o saldo nunca é baixado), 13 (`FileWriter` sem `close`: retorna `true` e não grava nada) |
| Alta | 4 | 7 (quantidade sem validação), 9 (linha do CSV sem validação), 11 (retorno ambíguo), 15 (`catch` vazio) |
| Média | 5 | 5, 8, 10, 14, 18 |
| Baixa | 5 | 1, 3, 4, 16, 19 |
| Conforme (N/A) | 3 | 2, 6, 17 |

**Os dois achados críticos, com a evidência:**
- **S18:** após 8 chamadas de `registrarSaida` que devolveram `true`, o arquivo `movimentacoes.txt` tem **0 bytes**. O `FileWriter` (L32) nunca recebe `flush()` nem `close()`, então o texto fica no buffer e é descartado.
- **S16:** com 10 unidades de P01, `registrarSaida("P01", 3)` e depois `registrarSaida("P01", 10)` devolvem `true`, e a consulta continua informando 10. A saída nunca atualiza o `estoque.csv`.

---

## 4. Grafos de fluxo de controle (Etapa 2)

### 4.1 Convenções adotadas

Construí o grafo sobre o **código original** (regra 3.1), seguindo a notação da Aula 10: cada nó representa um ou mais comandos sequenciais e cada aresta representa uma transferência de controle.

| Convenção | Como apliquei |
|---|---|
| Comandos sequenciais | Agrupados em um único nó até a próxima decisão ou ponto que pode lançar exceção (ex.: nó 5 de `consultarQuantidade` = L18 + L19). |
| Laço `while` | O teste do laço é um nó de decisão (nó 3). A aresta **F** representa o **término do laço** (fim do arquivo) e a aresta de volta 4 → 3 representa a próxima iteração. |
| `break` | Aresta própria 5 → 7, que sai do laço direto para o `return`. |
| `return` | `consultarQuantidade` tem um único `return` (nó 7 = saída). `registrarSaida` tem dois (`return true`, L35, e `return false`, L40), que convergem para um **nó de saída único** (nó 8). |
| Exceções modeladas | Somente `IOException` desviando para o `catch`, em cada comando que a lança (ver 4.2). Arestas tracejadas em vermelho. |
| Exceções **não** modeladas | `NumberFormatException` e `ArrayIndexOutOfBoundsException` em L18 não têm `catch`: elas **interrompem o método** e são propagadas ao chamador (inclusive atravessando `registrarSaida`). Não viram aresta para o nó de saída porque não seguem nenhum caminho do grafo até o `return`. Estão documentadas na planilha (item 9) e são cobertas por testes (CT08 a CT10). Erros da JVM (`OutOfMemoryError` etc.) também ficam fora do modelo. |
| `switch` | Não existe no código. Se existisse, um `switch` com *k* saídas contaria como *k − 1* decisões binárias, a mesma regra aplicada abaixo aos nós com saída excepcional. |
| Nó com 3 saídas | O nó 3 de `consultarQuantidade` (V, F e IOException) conta como **2 decisões binárias** na fórmula `V(G) = D + 1`. |

### 4.2 Arestas excepcionais modeladas

| Método | Aresta | Comando que lança | Exceção | Como induzir |
|---|---|---|---|---|
| `consultarQuantidade` | 2 → 6 | `new FileReader("estoque.csv")` (L13) | `FileNotFoundException` (subclasse de `IOException`) | arquivo ausente |
| `consultarQuantidade` | 3 → 6 | `leitor.readLine()` (L15) | `IOException` | falha de leitura depois de aberto: só com *test double* (ver 6.3) |
| `registrarSaida` | 3 → 6 | `new FileWriter("movimentacoes.txt", true)` (L32) | `IOException` | criar um **diretório** com o nome `movimentacoes.txt` (sondagem S20) |
| `registrarSaida` | 4 → 6 | `escrita.write(...)` (L33) | `IOException` | só com *test double*: no original o `write` apenas enche o buffer |

### 4.3 Código original com os nós marcados

```java
10  public int consultarQuantidade(String codigo) {
11      int quantidade = 0;                                                      // N1
12      try {                                                                    // N2
13          BufferedReader leitor = new BufferedReader(new FileReader("estoque.csv"));  // N2 (→N6)
14          String linha;                                                        // N2
15          while ((linha = leitor.readLine()) != null) {                        // N3 (V→N4, F→N7, exc→N6)
16              String[] colunas = linha.split(";");                             // N4
17              if (colunas[0].equals(codigo)) {                                 // N4 (V→N5, F→N3)
18                  quantidade = Integer.parseInt(colunas[1]);                   // N5
19                  break;                                                       // N5 (→N7)
20              }
21          }
22      } catch (IOException e) {                                                // N6
23          // Erro de leitura ignorado.                                         // N6 (→N7)
24      }
25      return quantidade;                                                       // N7 (saída)
26  }

28  public boolean registrarSaida(String codigo, int quantidade) {
29      int disponivel = consultarQuantidade(codigo);                            // N1
30      if (quantidade <= disponivel) {                                          // N2 (V→N3, F→N7)
31          try {                                                                // N3
32              FileWriter escrita = new FileWriter("movimentacoes.txt", true);  // N3 (→N6)
33              escrita.write(codigo + ";" + quantidade + "\n");                 // N4 (→N6)
34              ultimaMovimentacao = codigo;                                     // N5
35              return true;                                                     // N5 (→N8)
36          } catch (IOException e) {                                            // N6
37              // Falha ignorada.                                               // N6 (→N7)
38          }
39      }
40      return false;                                                            // N7 (→N8)
41  }                                                                            // N8 (saída única)
```

### 4.4 Grafo de `consultarQuantidade`

![Grafo de fluxo de controle de consultarQuantidade](diagramas/cfg_consultarQuantidade.png)

Fonte: [`diagramas/cfg_consultarQuantidade.puml`](diagramas/cfg_consultarQuantidade.puml)

| Nó | Linhas | Comando |
|---|---|---|
| 1 | L11 | `int quantidade = 0` (entrada) |
| 2 | L12-L14 | `try`; abre `BufferedReader(new FileReader("estoque.csv"))`; declara `linha` |
| 3 | L15 | `while ((linha = leitor.readLine()) != null)`: decisão |
| 4 | L16-L17 | `split(";")`; `if (colunas[0].equals(codigo))`: decisão |
| 5 | L18-L19 | `quantidade = Integer.parseInt(colunas[1])`; `break` |
| 6 | L22-L23 | `catch (IOException e)` vazio |
| 7 | L25 | `return quantidade` (saída) |

| # | Aresta | Condição |
|---|---|---|
| a1 | 1 → 2 | sequencial |
| a2 | 2 → 3 | arquivo aberto |
| a3 | 2 → 6 | `FileNotFoundException` em L13 |
| a4 | 3 → 4 | **V**: `readLine()` devolveu uma linha |
| a5 | 3 → 7 | **F**: fim do arquivo (término do laço) |
| a6 | 3 → 6 | `IOException` em `readLine()` (L15) |
| a7 | 4 → 5 | **V**: código da linha igual ao procurado |
| a8 | 4 → 3 | **F**: código diferente, volta ao laço |
| a9 | 5 → 7 | `break` |
| a10 | 6 → 7 | fim do `catch` |

### 4.5 Grafo de `registrarSaida`

![Grafo de fluxo de controle de registrarSaida](diagramas/cfg_registrarSaida.png)

Fonte: [`diagramas/cfg_registrarSaida.puml`](diagramas/cfg_registrarSaida.puml)

| Nó | Linhas | Comando |
|---|---|---|
| 1 | L29 | `disponivel = consultarQuantidade(codigo)` (entrada + chamada ao outro método) |
| 2 | L30 | `if (quantidade <= disponivel)`: decisão |
| 3 | L31-L32 | `try`; `new FileWriter("movimentacoes.txt", true)` |
| 4 | L33 | `escrita.write(codigo + ";" + quantidade + "\n")` |
| 5 | L34-L35 | `ultimaMovimentacao = codigo`; `return true` |
| 6 | L36-L37 | `catch (IOException e)` vazio |
| 7 | L40 | `return false` |
| 8 | — | saída única do método |

| # | Aresta | Condição |
|---|---|---|
| b1 | 1 → 2 | sequencial |
| b2 | 2 → 3 | **V**: `quantidade <= disponivel` |
| b3 | 2 → 7 | **F**: `quantidade > disponivel` |
| b4 | 3 → 4 | arquivo aberto para escrita |
| b5 | 3 → 6 | `IOException` ao abrir (L32) |
| b6 | 4 → 5 | `write` sem exceção |
| b7 | 4 → 6 | `IOException` no `write` (L33) |
| b8 | 5 → 8 | `return true` |
| b9 | 6 → 7 | fim do `catch`, segue para `return false` |
| b10 | 7 → 8 | `return false` |

### 4.6 Interação entre os dois métodos

![Diagrama de sequência da interação entre os métodos](diagramas/seq_interacao_metodos.png)

Fonte: [`diagramas/seq_interacao_metodos.puml`](diagramas/seq_interacao_metodos.puml)

O nó 1 de `registrarSaida` executa **um caminho inteiro** de `consultarQuantidade`. O que acontece lá dentro chega aqui só como um número:

| Caminho executado em `consultarQuantidade` | Valor que chega ao nó 1 | Efeito em `registrarSaida` |
|---|---|---|
| C3 (código encontrado) | saldo do arquivo | decisão correta no nó 2 |
| C2 / C4 (produto não encontrado) | `0` | só aceita `quantidade <= 0`, que hoje é aceita (S13) |
| C1 / C5 (falha de leitura engolida) | `0` | erro de arquivo vira "sem estoque"; `quantidade = 0` é aceita (S2) |
| linha malformada (NFE/AIOOBE em L18) | — (exceção) | `registrarSaida` é interrompido sem chegar ao nó 2 |

Por isso os testes de interação (CT22 e CT23) exercitam os dois métodos juntos.

---

## 5. Complexidade ciclomática (Etapa 2)

Fórmula: **V(G) = E − N + 2P**, com P = 1 (cada método é um grafo com um único componente conexo). Conferência por **regiões** (incluindo a externa, como na Aula 10) e por **decisões binárias**, `V(G) = D + 1`.

### 5.1 `consultarQuantidade`

```text
V(G) = 5 REGIÕES.
E = 10 ARESTAS.
N = 7 NÓS.
P = 1.
CÁLCULO: V(G) = E − N + 2P = 10 − 7 + 2 × 1 = 5
DECISÕES: nó 2 (abre ou lança) = 1; nó 3 (V / F / IOException) = 2; nó 4 (V / F) = 1  →  D = 4  →  V(G) = D + 1 = 5
```

| Região | Identificação (arestas que a delimitam) |
|---|---|
| R1 | Entre as duas arestas do laço: 3 → 4 (V) e 4 → 3 (F, próxima linha) |
| R2 | Ciclo 3 → 4 → 5 → 7 ← 3: código encontrado (`break`) × fim do arquivo |
| R3 | Ciclo 3 → 7 ← 6 ← 3: fim do arquivo × `IOException` em `readLine` |
| R4 | Ciclo 2 → 3 → 6 ← 2: exceção na abertura × exceção na leitura |
| R5 | Região externa |

Contei as regiões na imagem gerada (`diagramas/cfg_consultarQuantidade.png`), que não tem arestas cruzadas.

### 5.2 `registrarSaida`

```text
V(G) = 4 REGIÕES.
E = 10 ARESTAS.
N = 8 NÓS.
P = 1.
CÁLCULO: V(G) = E − N + 2P = 10 − 8 + 2 × 1 = 4
DECISÕES: nó 2 (if) = 1; nó 3 (abre ou lança) = 1; nó 4 (grava ou lança) = 1  →  D = 3  →  V(G) = D + 1 = 4
```

| Região | Identificação (arestas que a delimitam) |
|---|---|
| R1 | Ciclo 2 → 3 → 6 → 7 ← 2: saldo insuficiente × falha ao abrir o arquivo |
| R2 | Ciclo 3 → 4 → 6 ← 3: falha ao abrir × falha ao gravar |
| R3 | Ciclo 4 → 5 → 8 ← 7 ← 6 ← 4: gravação bem-sucedida × falha ao gravar |
| R4 | Região externa |

Contei as regiões na imagem gerada (`diagramas/cfg_registrarSaida.png`), que não tem arestas cruzadas.

### 5.3 Verificação automática

Para não depender de conta à mão, escrevi o script [`diagramas/verificacao/verificar_grafos.py`](diagramas/verificacao/verificar_grafos.py). Ele recebe as mesmas listas de nós e arestas das tabelas acima e confere:
- se E − N + 2P = D + 1;
- se cada caminho básico usa apenas arestas existentes;
- se os caminhos cobrem todas as arestas;
- se são **linearmente independentes** (o posto da matriz caminho × aresta é igual a V(G)).

Saída: [`evidencias/etapa2_verificacao_grafos.txt`](evidencias/etapa2_verificacao_grafos.txt), com resultado "TODAS AS VERIFICAÇÕES OK".

---

## 6. Caminhos básicos (Etapa 2)

Cada caminho acrescenta **pelo menos uma aresta nova** em relação aos anteriores. O conjunto não é único, mas o tamanho é fixo e igual a V(G). Não enumerei todos os caminhos possíveis: o laço gera infinitos caminhos (uma volta, duas voltas...), e qualquer um deles é combinação linear da base.

### 6.1 `consultarQuantidade` (V(G) = 5)

| Caminho | Sequência de nós | Arestas novas | Condição de execução | Retorno no original |
|---|---|---|---|---|
| C1 | 1; 2; 6; 7. | a1, a3, a10 | `estoque.csv` não existe | `0` |
| C2 | 1; 2; 3; 7. | a2, a5 | arquivo vazio: laço com **zero iterações** | `0` |
| C3 | 1; 2; 3; 4; 5; 7. | a4, a7, a9 | código na **1ª linha**: uma iteração + `break` | quantidade da linha |
| C4 | 1; 2; 3; 4; 3; 7. | a8 | uma linha com **outro código**, depois fim do arquivo | `0` |
| C5 | 1; 2; 3; 6; 7. | a6 | arquivo aberto, mas `readLine()` lança `IOException` | `0` |

### 6.2 `registrarSaida` (V(G) = 4)

| Caminho | Sequência de nós | Arestas novas | Condição de execução | Retorno no original |
|---|---|---|---|---|
| R1 | 1; 2; 7; 8. | b1, b3, b10 | `quantidade > disponivel` | `false` |
| R2 | 1; 2; 3; 4; 5; 8. | b2, b4, b6, b8 | `quantidade <= disponivel` e escrita sem exceção | `true` (mas nada é gravado, S18) |
| R3 | 1; 2; 3; 6; 7; 8. | b5, b9 | `movimentacoes.txt` não pode ser aberto | `false` |
| R4 | 1; 2; 3; 4; 6; 7; 8. | b7 | arquivo aberto, mas `write` lança `IOException` | `false` |

### 6.3 Caminhos difíceis de induzir e estratégia de simulação (item 2.6)

| Caminho | Por que é difícil | Estratégia |
|---|---|---|
| C5 (`readLine` lança) | O arquivo precisa abrir e falhar no meio da leitura, o que na prática só ocorre com falha de disco ou rede. O original não tem ponto de injeção: o `FileReader` é criado dentro do método (L13). | **Não executável no original sem alterar o código.** No revisado, o leitor é recebido por injeção, e um *stub* de `Reader` lança `IOException` no `read()`. |
| R4 (`write` lança) | O `FileWriter` do original grava em buffer, então o `write` de uma linha curta praticamente nunca falha. A falha real ocorreria no `flush`/`close`, que o código nem chama. | **Não executável no original.** No revisado, um *stub* de `Writer` lança `IOException` no `write`. |
| R3 (abrir `FileWriter` falha) | Depende de permissão ou do estado do sistema de arquivos. | **Induzível no original:** criar um diretório chamado `movimentacoes.txt` (S20). Alternativa: arquivo somente leitura (`chmod 444`), que não funciona se os testes rodarem como root. |
| C1 (abrir `FileReader` falha) | Fácil. | Não criar `estoque.csv` no diretório do teste. |
| Concorrência (verificar e depois gravar, item 19 da planilha) | Não determinística. | Fora do escopo dos caminhos básicos; tratada como limitação (seção 9). |

**Isolamento:**
- **Original:** usa caminhos relativos fixos (`estoque.csv`, `movimentacoes.txt`), resolvidos a partir do diretório em que a JVM foi iniciada, e o Java não permite trocar esse diretório depois. Por isso o script `testes/rodar_testes.sh` inicia a JVM dos testes do original dentro de uma pasta temporária, e cada teste apaga os dois arquivos antes de começar. Se alguém rodar a suíte do original fora do script, ela se recusa a executar (falta a propriedade `teste.isolado`), para não apagar arquivos reais.
- **Revisado:** recebe os caminhos pelo construtor, então cada teste usa uma pasta própria do JUnit (`@TempDir`).

---

## 7. Matriz de casos de teste

### 7.1 Planejamento (Etapa 2)

O **resultado esperado** descreve o comportamento correto da operação de estoque, e não o que o original faz hoje. Quando os dois divergem, o teste **falha no original** de propósito, para demonstrar o defeito (regra 3.7). A forma de sinalizar erro no revisado (exceção) é definida na Etapa 3.

| ID | Método | Caminho(s) | Tipo | Pré-condição (`estoque.csv` / estado) | Entrada | Resultado esperado |
|---|---|---|---|---|---|---|
| CT01 | consultarQuantidade | C3 | Normal (1 iteração) | `P01;10` / `P02;5` | `"P01"` | `10` |
| CT02 | consultarQuantidade | C4 + C3 (3 iterações) | Normal (várias iterações) | `P01;10` / `P02;5` / `P03;7` | `"P03"` | `7` |
| CT03 | consultarQuantidade | C2 | Limite (zero iterações) | arquivo vazio | `"P01"` | produto inexistente **sinalizado**, diferente de estoque 0 |
| CT04 | consultarQuantidade | C4 | Erro de negócio | `P02;5` | `"P01"` | produto inexistente **sinalizado** |
| CT05 | consultarQuantidade | C1 | Erro externo | `estoque.csv` ausente | `"P01"` | erro de leitura **sinalizado** (não `0`) |
| CT06 | consultarQuantidade | C5 | Erro externo | leitor que lança `IOException` no `read` | `"P01"` | erro de leitura **sinalizado** |
| CT07 | consultarQuantidade | C3 | Limite (saldo zero) | `P01;0` | `"P01"` | `0` (produto existe com saldo zero) |
| CT08 | consultarQuantidade | C3 | Borda (formato) | `P01; 10` | `"P01"` | `10` (espaço ignorado) |
| CT09 | consultarQuantidade | C3 | Inválida (arquivo) | `P01;abc` | `"P01"` | erro de formato que identifica a linha |
| CT10 | consultarQuantidade | C3 | Inválida (arquivo) | `P01;` | `"P01"` | erro de formato que identifica a linha |
| CT11 | consultarQuantidade | C3 | Borda (BOM UTF-8) | `﻿P01;10` | `"P01"` | `10` |
| CT12 | consultarQuantidade | — (validação) | Inválida (entrada) | `P01;10` | `null` | entrada rejeitada (`IllegalArgumentException`) |
| CT13 | registrarSaida | R2 (+ C3) | Normal | `P01;10` | `("P01", 3)` | `true`; `movimentacoes.txt` contém `P01;3`; `getUltimaMovimentacao()` = `"P01"` |
| CT14 | registrarSaida | R1 (+ C3) | Erro de negócio | `P01;10` / `P02;5` | `("P02", 8)` | `false`; nenhuma linha gravada |
| CT15 | registrarSaida | R2 (+ C3) | Limite (= saldo) | `P01;10` | `("P01", 10)` | `true` |
| CT16 | registrarSaida | R1 (+ C3) | Limite (saldo + 1) | `P01;10` | `("P01", 11)` | `false` |
| CT17 | registrarSaida | R3 (+ C3) | Erro externo | `P01;10`; `movimentacoes.txt` é um diretório | `("P01", 1)` | erro de gravação **sinalizado** (não `false`) |
| CT18 | registrarSaida | R4 (+ C3) | Erro externo | `P01;10`; escritor que lança `IOException` no `write` | `("P01", 1)` | erro de gravação **sinalizado** |
| CT19 | registrarSaida | — (validação) | Inválida (entrada) | `P01;10` | `("P01", 0)` | entrada rejeitada; nada gravado |
| CT20 | registrarSaida | — (validação) | Inválida (entrada) | `P01;10` | `("XYZ", -5)` | entrada rejeitada; nada gravado |
| CT21 | registrarSaida | — (validação) | Inválida (entrada) | `P01;10` | `(null, 0)` | entrada rejeitada; `getUltimaMovimentacao()` continua `""` |
| CT22 | registrarSaida | R1 (+ C1) | Interação | `estoque.csv` ausente | `("P01", 1)` | erro de leitura **propagado** (não "estoque insuficiente") |
| CT23 | registrarSaida | R2 e depois R1 (+ C3) | Interação / regra de saldo | `P01;10` | `("P01", 3)` e depois `("P01", 10)` | `true`, depois `false`; saldo consultado = `7` |
| CT24 | registrarSaida | — (validação) | Inválida / segurança | `P01;10` | `("X\nP01", 0)` | entrada rejeitada; nada gravado |
| CT25 | consultarQuantidade | C4 + C3 | Borda (formato) | linha em branco / `P01;10` | `"P01"` | `10` (linha em branco ignorada) |
| CT26 | consultarQuantidade | C3 | Inválida (arquivo) | `P01;10` / `P01;4` | `"P01"` | erro de formato que identifica a linha 2 (código repetido) |
| CT27 | consultarQuantidade | C3 | Inválida (arquivo) | `P01;-3` | `"P01"` | erro de formato que identifica a linha (saldo negativo) |

Acrescentei CT25 a CT27 **na Etapa 3**, ao escrever o revisado. Eles cobrem as regras novas de leitura do arquivo (linha em branco, código repetido e saldo negativo). Também rodo esses casos contra o original, para mostrar como ele se comporta nessas situações.

**Cobertura dos caminhos básicos:**

| Caminho | C1 | C2 | C3 | C4 | C5 | R1 | R2 | R3 | R4 |
|---|---|---|---|---|---|---|---|---|---|
| Casos de teste | CT05 | CT03 | CT01, CT07-CT11, CT26, CT27 | CT04, CT02, CT25 | CT06 | CT14, CT16, CT22 | CT13, CT15 | CT17 | CT18 |

**Teste de ciclos do `while` (L15), Aula 10:**

| Critério | Caso | Iterações |
|---|---|---|
| Zero iterações | CT03 (arquivo vazio) | 0 |
| Uma iteração | CT01 (código na 1ª linha) | 1 |
| Múltiplas iterações | CT02 (código na 3ª linha) | 3 |
| Limite: percorre tudo sem encontrar | CT04 (sai pela condição F, não pelo `break`) | 1 |

### 7.2 Resultados

Executei em 26/11/2026, com Java 17.0.16 e JUnit 5 (console standalone 1.10.2), pelo comando `bash testes/rodar_testes.sh`. Usei os mesmos 27 casos nas duas suítes, com o mesmo resultado esperado. A única diferença é o tipo de exceção que cobro: no original, que não tem exceções próprias, aceito qualquer exceção como "sinalizado"; no revisado, cobro o tipo exato (`ProdutoNaoEncontradoException`, `EstoqueException`). Fiz cada teste registrar o valor observado na saída, inclusive os que passam.

**Evidências:** [`evidencias/etapa3_testes_original.txt`](evidencias/etapa3_testes_original.txt) e [`evidencias/etapa3_testes_revisado.txt`](evidencias/etapa3_testes_revisado.txt) (linhas `observado = ...` de cada caso).

| ID | Observado no original | Original | Observado no revisado | Revisado |
|---|---|---|---|---|
| CT01 | `10` | ✔ passou | `10` | ✔ passou |
| CT02 | `7` | ✔ passou | `7` | ✔ passou |
| CT03 | `0` | ✘ falhou | `ProdutoNaoEncontradoException` | ✔ passou |
| CT04 | `0` | ✘ falhou | `ProdutoNaoEncontradoException` | ✔ passou |
| CT05 | `0` | ✘ falhou | `EstoqueException` (causa `NoSuchFileException`) | ✔ passou |
| CT06 | não executável (sem ponto de injeção) | ↷ ignorado | `EstoqueException` (causa: `IOException` do *stub*) | ✔ passou |
| CT07 | `0` | ✔ passou | `0` | ✔ passou |
| CT08 | `NumberFormatException: For input string: " 10"` | ✘ falhou | `10` | ✔ passou |
| CT09 | `NumberFormatException: For input string: "abc"` (não diz a linha) | ✘ falhou | `EstoqueException: estoque.csv, linha 1: quantidade não é um número inteiro` | ✔ passou |
| CT10 | `ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1` | ✘ falhou | `EstoqueException: estoque.csv, linha 1: quantidade não é um número inteiro` | ✔ passou |
| CT11 | `0` (BOM grudado no código) | ✘ falhou | `10` | ✔ passou |
| CT12 | `0` | ✘ falhou | `IllegalArgumentException` | ✔ passou |
| CT13 | `true`, mas `movimentacoes.txt` com **0 caracteres**; getter `"P01"` | ✘ falhou | `true`; arquivo com `P01;3`; getter `"P01"` | ✔ passou |
| CT14 | `false`; nada gravado | ✔ passou | `false`; nada gravado; `estoque.csv` intacto | ✔ passou |
| CT15 | `true` | ✔ passou | `true` | ✔ passou |
| CT16 | `false` | ✔ passou | `false` | ✔ passou |
| CT17 | `false` (igual a "estoque insuficiente") | ✘ falhou | `EstoqueException` (causa `FileSystemException: Is a directory`); saldo intacto; sem temporário | ✔ passou |
| CT18 | não executável (sem ponto de injeção) | ↷ ignorado | `EstoqueException` (causa: `IOException` do *stub*); saldo intacto; sem temporário | ✔ passou |
| CT19 | `true` (saída de 0 unidades aceita) | ✘ falhou | `IllegalArgumentException` | ✔ passou |
| CT20 | `true` (produto inexistente, −5 aceito) | ✘ falhou | `IllegalArgumentException` | ✔ passou |
| CT21 | `true`; getter passa a ser `null` | ✘ falhou | `IllegalArgumentException`; getter continua `""` | ✔ passou |
| CT22 | `false` (arquivo ausente parece "estoque insuficiente") | ✘ falhou | `EstoqueException` (causa `NoSuchFileException`) | ✔ passou |
| CT23 | `true`, `true`, saldo `10` (o saldo nunca baixa) | ✘ falhou | `true`, `false`, saldo `7` (também numa instância nova) | ✔ passou |
| CT24 | `true` | ✘ falhou | `IllegalArgumentException`; nada gravado | ✔ passou |
| CT25 | `10` | ✔ passou | `10` | ✔ passou |
| CT26 | `10` (usa a 1ª ocorrência em silêncio) | ✘ falhou | `EstoqueException: estoque.csv, linha 2: código repetido` | ✔ passou |
| CT27 | `-3` (saldo negativo aceito) | ✘ falhou | `EstoqueException: estoque.csv, linha 1: quantidade negativa` | ✔ passou |

| Resumo | Original | Revisado |
|---|---|---|
| Passaram | 7 | 27 |
| Falharam | 18 | 0 |
| Ignorados (não executáveis) | 2 (CT06, CT18) | 0 |

Os 7 casos que passam no original são os de caminho feliz da leitura (CT01, CT02, CT07, CT25) e as comparações de saldo (CT14, CT15, CT16). Todas as falhas repetem o que a sondagem da Etapa 1 já mostrava (S1-S21), agora como teste automatizado.

---

## 8. Correções implementadas e comparação antes × depois

O original continua intacto em [`original/`](original/). A versão corrigida está em [`revisado/`](revisado/) e tem três arquivos: [`EstoqueArquivo.java`](revisado/EstoqueArquivo.java), [`EstoqueException.java`](revisado/EstoqueException.java) e [`ProdutoNaoEncontradoException.java`](revisado/ProdutoNaoEncontradoException.java).

### 8.1 Decisões de projeto

| Decisão | Motivo |
|---|---|
| Erros viram exceção, nunca `0` ou `false` | Era o defeito central (itens 11 e 15): três situações diferentes devolviam o mesmo `0`. Agora `0` é só "produto com saldo zero" e `false` é só "saldo insuficiente". |
| `EstoqueException` é **checada** (`extends Exception`) | Falha de arquivo é previsível; o compilador obriga quem chama a tratar. A causa original (`IOException`, `NumberFormatException`) fica guardada em `getCause()`. |
| Produto inexistente é `ProdutoNaoEncontradoException` (subclasse de `EstoqueException`) | Quem quiser tratar "não existe" separado de "arquivo quebrado" consegue; quem não quiser trata só a classe-mãe. |
| Argumento inválido é `IllegalArgumentException` | Erro de quem chamou, não do arquivo: não faz sentido obrigar a tratar. |
| A saída **regrava `estoque.csv`** com o novo saldo | Escolha entre regravar o CSV ou descontar as movimentações na consulta. Regravar deixa a consulta igual à do original (lê um arquivo e devolve o número) e é mais simples de testar. |
| Regravação via arquivo temporário + `Files.move(..., ATOMIC_MOVE)` | Se o programa falhar no meio, o `estoque.csv` não fica pela metade. Ordem: (1) novo saldo no temporário; (2) linha em `movimentacoes.txt`, fechada; (3) o temporário substitui o CSV. Falha em (1) ou (2) não muda o saldo (CT17, CT18). |
| Caminhos pelo construtor; construtor sem argumentos mantém `estoque.csv` e `movimentacoes.txt` | Quem usava `new EstoqueArquivo()` continua funcionando; os testes passam uma pasta temporária. |
| Métodos `protected` que abrem os arquivos (`abrirLeitorEstoque`, `abrirEscritorMovimentacoes`) | São os pontos de injeção que faltavam: CT06 e CT18 trocam esses métodos por *stubs* que lançam `IOException`. |
| Códigos continuam diferenciando maiúsculas (`P01` ≠ `p01`) | Decisão consciente, documentada no Javadoc: tratar como iguais poderia juntar dois produtos diferentes. Espaços e BOM são removidos (CT08, CT11). |
| `getUltimaMovimentacao()` continua devolvendo só o código | Mantém a assinatura e o significado de quem já usa o método. Agora está documentado e só muda depois de uma saída gravada com sucesso (CT18, CT21). |

### 8.2 Problema × correção × teste

O número entre parênteses é o item da aba `CAIXA BRANCA (ESTÁTICO)` da planilha.

| Problema no original | Correção no revisado | Comprovado por |
|---|---|---|
| `FileWriter` nunca fechado: `true` com 0 bytes gravados (13) | `try-with-resources` no escritor; a linha só conta como gravada depois do `close()` | CT13 |
| Saldo nunca baixa (12) | Saída regrava `estoque.csv` com o novo saldo | CT23 |
| `catch` vazio nos dois métodos (15) | Nenhum `catch` vazio: os quatro `catch` relançam como `EstoqueException` com a causa, ou anexam a falha secundária com `addSuppressed` | CT05, CT06, CT17, CT18, CT22 |
| Retorno ambíguo: `0` e `false` para coisas diferentes (11) | Exceções distintas; `0` e `false` só têm um significado | CT03, CT04, CT05, CT17, CT22 |
| `quantidade` sem validação: 0 e negativa aceitas (7) | `quantidade <= 0` → `IllegalArgumentException` | CT19, CT20 |
| Código `null` ou vazio aceito (8) | `IllegalArgumentException` antes de abrir o arquivo | CT12, CT21 |
| Linha do CSV sem validação: NFE, AIOOBE (9) | Cada linha é conferida (2 colunas, código não vazio, inteiro ≥ 0, sem código repetido); a mensagem diz o número da linha e o conteúdo | CT09, CT10, CT26, CT27 |
| Espaço e BOM quebram a comparação (10) | `trim()` nos campos e remoção do BOM da 1ª linha | CT08, CT11 |
| Código com `;` ou quebra de linha forja linhas no arquivo (18) | `IllegalArgumentException` | CT24 |
| `BufferedReader` nunca fechado (14) | `try-with-resources` | inspeção do código (`lerEstoque`) |
| Charset dependente do sistema (16) | `StandardCharsets.UTF_8` na leitura e na escrita | inspeção do código |
| Sem Javadoc (1) e literais espalhados (4) | Javadoc em todos os métodos públicos e nas exceções; constantes para nomes de arquivo e separador | inspeção do código |
| Leitura e decisão sem sincronização (19) | `synchronized` nos três métodos públicos | sem teste automatizado (ver seção 9) |
| Sem ponto de injeção, C5 e R4 impossíveis de testar (5) | Caminhos pelo construtor + métodos `protected` de abertura | CT06, CT18 |

Como conferir que não sobrou `catch` vazio: `grep -n -A2 "catch" revisado/*.java`. Cada `catch` tem um `throw` ou um `addSuppressed` na linha seguinte.

### 8.3 Comparação antes × depois

| Métrica | Original | Revisado | Evidência |
|---|---|---|---|
| Casos da matriz que passam | 7 de 27 (18 falham, 2 não executáveis) | 27 de 27 | `evidencias/etapa3_testes_*.txt` |
| Caminhos básicos executáveis por teste | 7 de 9 (C5 e R4 não) | 9 de 9 | seção 7.2 |
| `catch` vazios | 2 | 0 | `grep` acima |
| Recursos sem fechar | 2 (`BufferedReader`, `FileWriter`) | 0 | inspeção do código |
| Bytes gravados por uma saída de `P01;3` | 0 | 6 (`P01;3\n`) | CT13 |
| Saldo depois de tirar 3 de 10 | 10 | 7 | CT23 |
| Exceções não tratadas que escapam (NFE, AIOOBE) | 2 tipos | 0 (viram `EstoqueException` com a linha) | CT08, CT09, CT10 |

**V(G) antes × depois.** Para comparar os dois com a mesma régua, contei as decisões por palavra-chave (`if`, `while`, `for`, `catch`, `&&`, `||`; V(G) = D + 1) com o script [`contar_decisoes.py`](diagramas/verificacao/contar_decisoes.py). Nessa régua o original dá 4 e 3, e não 5 e 4 como no grafo da seção 5: no grafo, cada comando que pode lançar `IOException` ganhou uma aresta própria até o `catch`; aqui um `catch` conta 1.

| Método | V(G) original | V(G) revisado | Observação |
|---|---|---|---|
| `consultarQuantidade` | 4 | 1 | Só valida e delega para `lerEstoque` e `buscar` |
| `registrarSaida` | 3 | 3 | Duas decisões: quantidade válida e saldo suficiente |
| `validarCodigo` (novo) | — | 6 | Nulo, vazio, `;`, `\n`, `\r` (cada `\|\|` conta) |
| `lerEstoque` (novo) | — | 9 | Laço, BOM (3 condições), linha em branco, código repetido, `catch` |
| `interpretarLinha` (novo) | — | 5 | Nº de colunas, código vazio, número inválido, negativo |
| `buscar` (novo) | — | 3 | |
| `gravarSaida` (novo) | — | 3 | |
| `apagarTemporario` (novo) | — | 3 | |
| **Soma de todos os métodos** (sem construtores) | **8** | **38** | inclui `getUltimaMovimentacao` (1 → 1) e os métodos sem decisão (V(G) = 1 cada) |

A complexidade **total** subiu, e isso é esperado: o original era simples porque não validava nada nem tratava erro algum. O que importa é que cada decisão nova corresponde a uma regra que tem teste (seção 8.2), e que nenhum método passou de V(G) = 9. O maior, `lerEstoque`, é o primeiro candidato a uma próxima refatoração (separar a remoção do BOM e a checagem de código repetido).

Saída completa da contagem: [`evidencias/etapa3_vg_antes_depois.txt`](evidencias/etapa3_vg_antes_depois.txt).

---

## 9. Limitações

- **C5 e R4 não são executáveis no original** sem alterar o código. No revisado, testei os dois com *stubs*. Isso prova que o código trata a falha, mas não reproduz uma falha real de disco.
- **Concorrência (item 19):** `synchronized` só protege chamadas na **mesma instância**. Duas instâncias, ou dois programas, usando o mesmo arquivo ao mesmo tempo ainda podem ler o mesmo saldo. Resolver isso exigiria trava de arquivo (`FileChannel.lock`). Não há teste automatizado de concorrência: o resultado não é determinístico.
- **Janela entre gravar a movimentação e trocar o CSV:** se o `Files.move` final falhar (por exemplo, disco removido nesse instante), a movimentação fica registrada sem a baixa no saldo. A exceção é lançada, mas os dois arquivos ficam inconsistentes. Não testei esse caso.
- **A regravação normaliza o `estoque.csv`:** linhas em branco, espaços extras e BOM somem na primeira saída registrada.
- **Cabeçalho não é aceito:** um arquivo que comece com `codigo;quantidade` gera erro de formato na linha 1. O formato esperado está no Javadoc.
- **Os testes do original dependem do script**, porque o original grava no diretório atual (seção 6.3).
- **Não usei ferramenta de cobertura** (JaCoCo): argumentei a cobertura pelos caminhos básicos da Etapa 2, sem medir por linha.
- **100% dos caminhos básicos não garante ausência de defeitos** (Aula 10): os caminhos testam as decisões, não todas as combinações de dados.

## 10. Conclusão e referências

Com o teste de caixa branca, encontrei no `EstoqueArquivo` defeitos que um teste de caixa preta dificilmente explicaria. O mais grave é invisível pela interface: `registrarSaida` devolve `true`, mas o `FileWriter` nunca é fechado e **nada chega ao disco** (CT13, sondagem S18). Somado ao saldo que nunca baixa (CT23), isso faz a classe aceitar qualquer quantidade de saídas sem registrar nenhuma.

O que cada técnica das aulas me mostrou:
- **Análise estática** (Etapa 1): encontrei 16 não conformidades em 19 itens e comprovei cada uma com a linha, o trecho e uma execução do original (S1-S21). Minha régua foi não escrever nada que eu não conseguisse reproduzir.
- **Grafo e V(G)** (Etapa 2, Aula 10): ao modelar as arestas de exceção, vi que os dois métodos têm caminhos (C1, C5, R3, R4) que terminam em `catch` vazio e devolvem um valor "normal". O V(G) = 5 e 4 me deu o número mínimo de testes, e os caminhos C5 e R4 mostraram onde o código não é testável sem mudanças.
- **Caminhos básicos e matriz** (Etapa 2): defini caminho, pré-condição, entrada e resultado esperado de cada caso **antes** de escrever o revisado. Escrevi o resultado esperado pelo comportamento correto, e não pelo do original; por isso 18 dos 27 casos falham nele.
- **Interação entre métodos** (Aula 11): o erro de `consultarQuantidade` chega em `registrarSaida` como "estoque zero". Arquivo ausente vira "estoque insuficiente" (CT22), e uma linha malformada derruba os dois métodos com uma exceção não tratada.
- **Automação** (Aula 11: "testar uma vez, manual" → "padronizar e automatizar"): automatizei a matriz para rodar contra os dois códigos com um comando, e guardei a saída como evidência.

Minha versão revisada passa nos 27 casos, não tem `catch` vazio nem recurso aberto, e torna testáveis os dois caminhos que no original não eram (CT06 e CT18). Em troca, a complexidade total subiu (seção 8.3), e ficaram limitações que conheço e documentei (seção 9), principalmente a concorrência entre processos.

**Referências**
- PRESSMAN, Roger S.; MAXIM, Bruce R. *Engenharia de Software: Uma Abordagem Profissional*. 8. ed. Porto Alegre: AMGH, 2016.
- Material das Aulas 10 (Teste de Caixa Branca) e 11 (Teste de Caixa Cinza) da disciplina UX/UI e Testes de Software.
- Repositório de exemplo do professor, usado como modelo de estrutura do README: <https://github.com/dr-ohata/calculadora_refatoracao>.
- JUnit 5 User Guide: <https://junit.org/junit5/docs/current/user-guide/>.
- PlantUML, guia de linguagem: <https://plantuml.com/>.

---

## 11. Como fiz o trabalho (reprodução e autoria)

### 11.1 Passo a passo para reproduzir do zero

Está na [seção 2.2](#22-passo-a-passo). Antes da entrega, clonei o repositório numa pasta separada, baixei as duas ferramentas e executei todos os comandos da seção 2.2. As evidências geradas saíram iguais às versionadas; só mudaram datas e tempos de execução.

### 11.2 O que copiei ou reaproveitei

| Material | Origem | Como usei |
|---|---|---|
| `original/EstoqueArquivo.java` | Imagem do Cenário 2 fornecida pelo professor | **Transcrevi** da imagem sem nenhuma alteração e conferi a numeração das linhas (L13, L18, L32...). |
| `PLANO_DE_TESTE.xlsx` | Modelo fornecido pelo professor | Preenchi só a aba `CAIXA BRANCA (ESTÁTICO)` e acrescentei cinco colunas à direita (descrição, categoria, severidade, justificativa e risco). Conferi por script que as outras quatro abas continuam iguais ao modelo. |
| Estrutura do README | Repositório de exemplo do professor (seção 10) | Usei como modelo de seções; o conteúdo é meu. |
| Notação dos grafos, V(G), regiões e tabelas de caminhos | Aula 10 | Segui o formato da aula ("CAMINHO 1 = 1; 2; 6; 7.", tabela de regiões com a externa por último). |
| JUnit 5 e PlantUML | Maven Central | Usei como ferramentas, sem alteração. Não fazem parte do repositório. |

Não copiei código de terceiros para `revisado/` nem para `testes/`.

### 11.3 Como trabalhei e quais ferramentas usei

Fiz o trabalho pelo terminal, etapa por etapa, seguindo a ordem do enunciado e o conteúdo das Aulas 10 e 11. As decisões do trabalho foram minhas:
- usar JUnit 5 nos testes e PlantUML nos diagramas;
- separar os nós de abertura e de escrita no grafo de `registrarSaida`;
- acrescentar colunas à planilha para justificar a severidade de cada item;
- no revisado, regravar o `estoque.csv` a cada saída, em vez de descontar as movimentações na consulta.

Usei o **Claude Code** (assistente de IA, no terminal) como ferramenta de apoio, para agilizar a escrita do código, dos scripts e do texto e para organizar o material das aulas. Não aceitei nada sem conferir. **Toda afirmação técnica deste README tem uma execução que a comprova:**
- reproduzi cada defeito da análise estática no original sem alterações (S1-S21, `evidencias/etapa1_sondagem_original.txt`);
- conferi por script as contas do grafo: N, E, V(G) pelas três formas, validade e independência dos caminhos (`evidencias/etapa2_verificacao_grafos.txt`). Contei as regiões na imagem gerada;
- os resultados da seção 7.2 vêm da execução dos testes, e não de previsão (`evidencias/etapa3_testes_*.txt`).

Nessa conferência, encontrei e corrigi:
- dois casos de teste com a mesma entrada (CT14 e CT16);
- a largura da coluna C da planilha, que o modelo definia como intervalo C:D;
- um teste que publicava valor vazio no relatório do JUnit;
- uma soma errada do V(G) total na seção 8.3.

### 11.4 Linha do tempo

| Data | O que fiz | Evidência |
|---|---|---|
| 25/11/2026 | Li o material, transcrevi o original, executei a sondagem S1-S21 e preenchi a aba `CAIXA BRANCA (ESTÁTICO)` com 19 itens | `evidencias/etapa1_sondagem_original.txt`, `PLANO_DE_TESTE.xlsx` |
| 25-26/11/2026 | Desenhei os grafos, calculei o V(G), identifiquei as regiões e os 9 caminhos básicos e montei a matriz CT01-CT24 | `diagramas/`, `evidencias/etapa2_verificacao_grafos.txt` |
| 26/11/2026 | Escrevi o código revisado e os testes JUnit 5 (CT01-CT27) contra os dois códigos, e medi o V(G) antes × depois | `revisado/`, `testes/`, `evidencias/etapa3_*` |
| 28/11/2026 | Escrevi a conclusão e o passo a passo, reproduzi tudo num clone limpo e publiquei o repositório | este README |
| 28/11/2026 | Criei a demonstração executável da versão corrigida e reescrevi a seção 2 como indicação de entrega | `testes/demo/`, `evidencias/etapa3_demo_revisado.txt` |
