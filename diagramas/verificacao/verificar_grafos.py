"""Confere N, E, V(G), validade, cobertura de arestas e independência linear dos caminhos básicos.
Uso: python3 diagramas/verificacao/verificar_grafos.py   (só biblioteca padrão)"""
from fractions import Fraction

GRAFOS = {
    "consultarQuantidade": {
        "nos": [1, 2, 3, 4, 5, 6, 7],
        # (origem, destino, rótulo). 3->4 e 4->3 são arestas distintas (ida e volta do laço).
        "arestas": [(1, 2, ""), (2, 3, ""), (2, 6, "IOException L13"), (3, 4, "V"), (3, 7, "F fim do laço"),
                    (3, 6, "IOException L15"), (4, 5, "V"), (4, 3, "F próxima linha"), (5, 7, "break"), (6, 7, "")],
        "decisoes": {2: 1, 3: 2, 4: 1},  # nó: (nº de saídas - 1)
        "caminhos": {"C1": [1, 2, 6, 7], "C2": [1, 2, 3, 7], "C3": [1, 2, 3, 4, 5, 7],
                     "C4": [1, 2, 3, 4, 3, 7], "C5": [1, 2, 3, 6, 7]},
    },
    "registrarSaida": {
        "nos": [1, 2, 3, 4, 5, 6, 7, 8],
        "arestas": [(1, 2, ""), (2, 3, "V"), (2, 7, "F"), (3, 4, ""), (3, 6, "IOException L32"), (4, 5, ""),
                    (4, 6, "IOException L33"), (5, 8, "return true"), (6, 7, ""), (7, 8, "return false")],
        "decisoes": {2: 1, 3: 1, 4: 1},
        "caminhos": {"R1": [1, 2, 7, 8], "R2": [1, 2, 3, 4, 5, 8], "R3": [1, 2, 3, 6, 7, 8],
                     "R4": [1, 2, 3, 4, 6, 7, 8]},
    },
}

def posto(m):
    m = [[Fraction(x) for x in l] for l in m]; r = 0
    for c in range(len(m[0]) if m else 0):
        p = next((i for i in range(r, len(m)) if m[i][c] != 0), None)
        if p is None: continue
        m[r], m[p] = m[p], m[r]
        for i in range(len(m)):
            if i != r and m[i][c] != 0:
                f = m[i][c] / m[r][c]; m[i] = [a - f * b for a, b in zip(m[i], m[r])]
        r += 1
    return r

ok_geral = True
for nome, g in GRAFOS.items():
    N, E, P = len(g["nos"]), len(g["arestas"]), 1
    v = E - N + 2 * P
    d1 = sum(g["decisoes"].values()) + 1
    # cada nó de decisão tem (saídas - 1) decisões binárias equivalentes
    saidas = {n: sum(1 for a in g["arestas"] if a[0] == n) for n in g["nos"]}
    dec_ok = all(saidas[n] - 1 == k for n, k in g["decisoes"].items()) and \
             all(saidas[n] <= 1 for n in g["nos"] if n not in g["decisoes"])
    idx = {(a, b): i for i, (a, b, _) in enumerate(g["arestas"])}
    vetores, cobertas, validos = [], set(), True
    print(f"\n=== {nome}: N={N} E={E} P={P} -> V(G)=E-N+2P={v} | D+1={d1} | regiões (Euler, grafo planar)={E-N+2}")
    for cid, cam in g["caminhos"].items():
        vet = [0] * E; novas = []
        for a, b in zip(cam, cam[1:]):
            if (a, b) not in idx: validos = False; print(f"  {cid}: aresta inexistente {a}->{b}"); continue
            i = idx[(a, b)]; vet[i] += 1
            if i not in cobertas: novas.append(f"{a}->{b}")
            cobertas.add(i)
        vetores.append(vet)
        print(f"  {cid} = {'; '.join(map(str, cam))}.  arestas novas: {', '.join(novas) or 'NENHUMA'}")
    rk = posto(vetores)
    checks = {"nº de caminhos = V(G)": len(g["caminhos"]) == v, "D+1 = V(G)": d1 == v,
              "saídas dos nós coerentes com D": dec_ok, "caminhos válidos (início/fim/arestas)": validos and
              all(c[0] == g["nos"][0] and c[-1] == g["nos"][-1] for c in g["caminhos"].values()),
              "todas as arestas cobertas": len(cobertas) == E, f"posto = {rk} = V(G) (independência linear)": rk == v}
    for k, val in checks.items():
        print(f"  [{'OK' if val else 'FALHA'}] {k}"); ok_geral &= val
print("\nRESULTADO:", "TODAS AS VERIFICAÇÕES OK" if ok_geral else "HÁ FALHAS")
