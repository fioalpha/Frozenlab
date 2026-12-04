# FrozenLab

Projeto de estudo de **frozen frames** no Android (frames que levam mais de 700 ms) e de como investigá-los
com o **Perfetto**. Ele junta um guia em três partes e um app de laboratório em que cada exercício reproduz uma
causa real de frozen frame e vive numa **tag do git**, com outra tag para a solução.

## Documentação

Leia nesta ordem:

| # | Documento | Conteúdo |
| --- | --- | --- |
| 1 | [Como o Android desenha a tela](docs/01-renderizacao.md) | VSYNC, Choreographer e `doFrame`, measure/layout/draw, RenderThread, SurfaceFlinger e FrameTimeline |
| 2 | [Frozen frames e análise no Perfetto](docs/02-frozen-frames-e-perfetto.md) | Causas, captura do trace, roteiro de investigação, thread state, SQL, memória, singletons e AndroidView |
| 3 | [O laboratório FrozenLab](docs/03-laboratorio.md) | Setup, uso das tags e checklist dos 12 exercícios |
| — | [Principais causas e fontes](docs/04-causas-e-fontes.md) | Pesquisa de referência: ranking das causas, sinais no Perfetto, cobertura no lab e links das fontes |

## Começo rápido

Requisitos: Android Studio recente, um aparelho físico com Android 12+ (de preferência de entrada) e `adb` no
PATH.

```bash
git tag -n                               # lista os exercícios
git checkout ex02-trabalho-ou-espera     # escolha um exercício
# rode a variante release no aparelho
scripts/capture.sh 20                    # grave e toque nos botões do exercício
# abra traces/*.perfetto-trace em https://ui.perfetto.dev
git diff ex02-trabalho-ou-espera ex02-solucao
git checkout ex02-solucao                # grave de novo e compare
```

Rode sempre a variante **release**: ela já sai assinada com a chave de debug e `profileable`, e o build debug
distorce os tempos. Os slices `Lab:*` marcam onde cada caso começa no trace.

## Exercícios

Cada tag inclui os exercícios anteriores e suas soluções. A pergunta e o que procurar no trace estão no
comentário de cada arquivo.

| Tag | Exercício | Código | Solução |
| --- | --- | --- | --- |
| `ex01-base` | Linha de base | [Ex01Base.kt](app/src/main/java/com/example/frozenlab/cases/Ex01Base.kt) | — |
| `ex02-trabalho-ou-espera` | CPU, I/O e binder no main thread | [Ex02TrabalhoOuEspera.kt](app/src/main/java/com/example/frozenlab/cases/Ex02TrabalhoOuEspera.kt) | [`ex02-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex02Solucao.kt) |
| `ex03-quem-acordou` | Lock contention | [Ex03QuemAcordou.kt](app/src/main/java/com/example/frozenlab/cases/Ex03QuemAcordou.kt) | [`ex03-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex03Solucao.kt) |
| `ex04-bitmaps` | Bitmap gigante, edição de foto e galeria | [Ex04Bitmaps.kt](app/src/main/java/com/example/frozenlab/cases/Ex04Bitmaps.kt) | [`ex04-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex04Solucao.kt) |
| `ex05-json` | JSON de ~12 MB no main thread | [Ex05Json.kt](app/src/main/java/com/example/frozenlab/cases/Ex05Json.kt) | [`ex05-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex05Solucao.kt) |
| `ex06-singleton` | Singleton pesado e warm-up atrasado | [Ex06Singleton.kt](app/src/main/java/com/example/frozenlab/cases/Ex06Singleton.kt) | [`ex06-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex06Solucao.kt) |
| `ex07-heap` | Heap no limite (leak) | [Ex07Heap.kt](app/src/main/java/com/example/frozenlab/cases/Ex07Heap.kt) | [`ex07-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex07Solucao.kt) |
| `ex08-tela-complexa` | Abrir tela com weights aninhados | [Ex08TelaComplexa.kt](app/src/main/java/com/example/frozenlab/cases/Ex08TelaComplexa.kt) | [`ex08-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex08Solucao.kt) |
| `ex09-lista` | RecyclerView com `notifyDataSetChanged` | [Ex09Lista.kt](app/src/main/java/com/example/frozenlab/cases/Ex09Lista.kt) | [`ex09-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex09Solucao.kt) |
| `ex10-onstop` | `apply()` em massa e trocar de tela | [Ex10OnStop.kt](app/src/main/java/com/example/frozenlab/cases/Ex10OnStop.kt) | [`ex10-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex10Solucao.kt) |
| `ex11-cpu-disputada` | Threads do app disputando CPU | [Ex11CpuDisputada.kt](app/src/main/java/com/example/frozenlab/cases/Ex11CpuDisputada.kt) | [`ex11-solucao`](app/src/main/java/com/example/frozenlab/cases/Ex11Solucao.kt) |
| `ex12-baseline-profile` | Macrobenchmark com e sem Baseline Profile | [FrozenLabBenchmark.kt](benchmark/src/main/java/com/example/frozenlab/benchmark/FrozenLabBenchmark.kt) | — |

Os links de código apontam para a versão completa (`main`). Numa tag anterior, os arquivos dos exercícios
seguintes ainda não existem.

## Estrutura

| Caminho | O que é |
| --- | --- |
| [`docs/`](docs/) | Guia em três partes e pesquisa de causas e fontes |
| [`app/.../FrozenLabActivity.kt`](app/src/main/java/com/example/frozenlab/FrozenLabActivity.kt) | Tela única: um botão por caso |
| [`app/.../LabCases.kt`](app/src/main/java/com/example/frozenlab/LabCases.kt) | Registro dos exercícios: cada tag acrescenta uma linha |
| [`app/.../cases/`](app/src/main/java/com/example/frozenlab/cases/) | Um arquivo por exercício e um por solução |
| [`app/.../LabAssets.kt`](app/src/main/java/com/example/frozenlab/LabAssets.kt) | Dados pesados gerados em background (PNG e JSON) |
| [`app/.../HeavyService.kt`](app/src/main/java/com/example/frozenlab/HeavyService.kt) | Singleton caro (exercícios 6 e 12) |
| [`app/.../ComplexScreenActivity.kt`](app/src/main/java/com/example/frozenlab/ComplexScreenActivity.kt) | Tela complexa (exercícios 8 e 10) |
| [`benchmark/`](benchmark/) | Macrobenchmark e gerador de Baseline Profile (a partir da `ex12-baseline-profile`) |
| [`perfetto/frozenlab.pbtx`](perfetto/frozenlab.pbtx) | Config de captura do Perfetto |
| [`perfetto/queries.sql`](perfetto/queries.sql) | Consultas SQL para a aba Query do Perfetto |
| [`scripts/capture.sh`](scripts/capture.sh) | Grava um trace no aparelho e baixa para `traces/` |

Versões: AGP 8.7.3, Gradle 8.11.1, Kotlin 2.0.21, compileSdk 35, minSdk 26. O Android Studio pode sugerir
atualizações; pode aceitar.
