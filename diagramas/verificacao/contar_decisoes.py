"""Conta as decisões de cada método Java e calcula V(G) = D + 1 (Etapa 3, comparação antes x depois).

Regra de contagem, igual para o original e o revisado: cada `if`, `while`, `for`, `catch`, `&&` e `||`
vale 1 decisão. Comentários e textos entre aspas são ignorados. É uma contagem por palavra-chave:
no grafo da Etapa 2 cada ponto que lança IOException virou uma aresta própria até o catch, por isso
lá o V(G) do original deu 5 e 4, e aqui dá 4 e 3 (um catch conta 1).

Uso: python3 diagramas/verificacao/contar_decisoes.py original/EstoqueArquivo.java revisado/EstoqueArquivo.java
Só usa a biblioteca padrão.
"""
import re,sys
def metodos(src):
    out=[];lines=src.split('\n')
    sig=re.compile(r'^\s*(public|private|protected)[^=;(]*\b(\w+)\s*\([^;]*$')
    i=0
    while i<len(lines):
        m=sig.match(lines[i])
        if m and 'class ' not in lines[i]:
            name=m.group(2);depth=0;body=[];started=False
            while i<len(lines):
                l=lines[i];body.append(l)
                depth+=l.count('{')-l.count('}')
                if '{' in l: started=True
                if started and depth==0: break
                i+=1
            out.append((name,'\n'.join(body)))
        i+=1
    return out
for f in sys.argv[1:]:
    src=open(f,encoding='utf-8').read()
    src=re.sub(r'/\*.*?\*/','',src,flags=re.S); src=re.sub(r'//.*','',src); src=re.sub(r'"(\\.|[^"\\])*"','""',src)
    print('==',f)
    for n,b in metodos(src):
        b2=b.split('\n',1)[1] if '\n' in b else ''
        d={k:len(re.findall(p,b2)) for k,p in [('if',r'\bif\s*\('),('while',r'\bwhile\s*\('),('for',r'\bfor\s*\('),('catch',r'\bcatch\s*\('),('&&',r'&&'),('||',r'\|\|')]}
        D=sum(d.values())
        print(f'{n:28s} D={D}  V(G)={D+1}  ' + '  '.join(f'{k}={v}' for k,v in d.items() if v))
