# FrozenLab

App Android para estudar **frozen frames** (frames acima de 700 ms) com o **Perfetto**.
Cada exercício reproduz uma causa real de frozen frame e vive numa **tag do git**. A maioria tem uma
tag de **solução**, para você gravar o problema e a correção no mesmo trace e comparar.

Material de apoio: o guia *Frozen frames no Android: do pixel ao Perfetto* (parte 1: renderização,
parte 2: frozen frames e Perfetto, parte 3: este lab).

## Requisitos

- Android Studio recente (AGP 8.7, Gradle 8.11, Kotlin 2.0; o Studio pode sugerir atualizar, pode aceitar).
- Aparelho físico com Android 12+ (FrameTimeline) e depuração USB. De preferência um aparelho de entrada:
  frozen frames aparecem muito mais neles.
- `adb` no PATH para usar `scripts/capture.sh`.

## Como usar

```bash
git tag -n                          # lista os exercícios
git checkout ex02-trabalho-ou-espera
```

1. Abra o projeto no Android Studio e rode a variante **release** (já assinada com a chave de debug e
   `profileable`, para tempos realistas).
2. Grave um trace: `scripts/capture.sh 20` (ou cole `perfetto/frozenlab.pbtx` em ui.perfetto.dev).
3. Durante a gravação, toque nos botões do exercício. Os slices `Lab:*` marcam onde cada caso começa.
4. Abra o trace em https://ui.perfetto.dev e responda a pergunta do exercício (está no comentário do
   arquivo em `app/src/main/java/com/example/frozenlab/cases/`).
5. Veja a solução e compare:

```bash
git diff ex02-trabalho-ou-espera ex02-solucao     # o que mudou
git checkout ex02-solucao                          # rode e grave de novo
```

Cada tag inclui todos os exercícios anteriores, então na tag de um exercício você também tem os botões
das soluções anteriores. Consultas SQL prontas para a aba Query do Perfetto: `perfetto/queries.sql`.

## Exercícios

| Tag | Exercício | Pergunta | Solução |
| --- | --- | --- | --- |
| `ex01-base` | Linha de base | Quanto duram um doFrame e um DrawFrame normais? | — |
| `ex02-trabalho-ou-espera` | CPU, I/O e binder no main thread | Pelo thread state, qual é trabalho e qual é espera? | `ex02-solucao` |
| `ex03-quem-acordou` | Lock contention | Quem acordou o main thread? | `ex03-solucao` |
| `ex04-bitmaps` | Bitmap gigante, edição de foto, galeria | O tempo está no main thread ou no RenderThread? | `ex04-solucao` |
| `ex05-json` | JSON de ~12 MB no main thread | Qual etapa pesa mais e quanto o RSS sobe? | `ex05-solucao` |
| `ex06-singleton` | Singleton pesado e warm-up atrasado | Por que "fazer em background" não resolveu? | `ex06-solucao` |
| `ex07-heap` | Heap no limite (leak) | Onde aparece o GC bloqueante? | `ex07-solucao` |
| `ex08-tela-complexa` | Abrir tela com weights aninhados | O tempo está no build ou no measure? | `ex08-solucao` |
| `ex09-lista` | RecyclerView com notifyDataSetChanged | Quantos binds para mudar um item? | `ex09-solucao` |
| `ex10-onstop` | `apply()` em massa e trocar de tela | Por que o tempo aparece no activityStop? | `ex10-solucao` |
| `ex11-cpu-disputada` | Threads do app disputando CPU | Quanto tempo o main thread passou Runnable? | `ex11-solucao` |
| `ex12-baseline-profile` | Macrobenchmark com e sem Baseline Profile | Quanto o perfil reduz o custo do exercício 6? | — |

## Estrutura

```
app/src/main/java/com/example/frozenlab/
  FrozenLabActivity.kt     tela única: um botão por caso
  LabCases.kt              registro dos exercícios (uma linha por tag)
  cases/ExNN*.kt           um arquivo por exercício e um por solução
  LabAssets.kt             dados pesados gerados em background (PNG, JSON)
  HeavyService.kt          singleton caro (exercícios 6 e 12)
  ComplexScreenActivity.kt tela complexa (exercícios 8 e 10)
benchmark/                 Macrobenchmark + gerador de Baseline Profile (a partir da ex12)
perfetto/                  config de captura e consultas SQL
scripts/capture.sh         grava e baixa um trace
```
