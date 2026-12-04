# 3. O laboratório FrozenLab

O FrozenLab é este projeto Android: 12 exercícios, um por tag do git. Do 2 ao 11, cada exercício tem uma tag
de solução (`exNN-solucao`), para você gravar o problema e a correção no mesmo trace e comparar.

Antes de começar, leia a [parte 1](01-renderizacao.md) e a [parte 2](02-frozen-frames-e-perfetto.md).

## Setup e captura

Rode sempre a variante **release**: ela já sai assinada com a chave de debug e `profileable`, e o build debug
distorce os tempos.

1. Abra a pasta do projeto no Android Studio. Aceite as atualizações de AGP e Gradle que ele sugerir.
2. Use um aparelho físico com Android 12+, de preferência de entrada.
3. Grave com `scripts/capture.sh 20` (precisa do `adb` no PATH) ou cole
   [`perfetto/frozenlab.pbtx`](../perfetto/frozenlab.pbtx) em ui.perfetto.dev.
4. No Perfetto, os slices `Lab:*` marcam onde cada caso começa, e
   [`perfetto/queries.sql`](../perfetto/queries.sql) tem as consultas prontas.

## Como usar as tags

Cada tag inclui todos os exercícios anteriores e suas soluções. A pergunta de cada exercício e o que procurar
no trace estão no comentário do arquivo em
[`app/src/main/java/com/example/frozenlab/cases/`](../app/src/main/java/com/example/frozenlab/cases/).

```
git tag -n                              # lista os exercícios
git checkout ex04-bitmaps               # rode, grave e investigue
git diff ex04-bitmaps ex04-solucao      # veja o que a solução mudou
git checkout ex04-solucao               # rode e grave de novo para comparar
git checkout main                       # volta para a versão completa
```

## Exercícios

Marque cada um quando conseguir responder a pergunta só pelo trace, sem olhar o código.

- [ ] `ex01-base`: quanto duram um `doFrame` e um `DrawFrame` normais?
- [ ] `ex02-trabalho-ou-espera` → `ex02-solucao`: CPU, I/O e binder no main thread. Pelo thread state, qual é
  trabalho e qual é espera?
- [ ] `ex03-quem-acordou` → `ex03-solucao`: lock contention. Quem acordou o main thread?
- [ ] `ex04-bitmaps` → `ex04-solucao`: bitmap gigante, edição de foto e galeria. O tempo está no main thread
  ou no RenderThread?
- [ ] `ex05-json` → `ex05-solucao`: JSON de ~12 MB no main thread. Qual etapa pesa mais, e quanto o RSS sobe?
- [ ] `ex06-singleton` → `ex06-solucao`: singleton pesado e warm-up atrasado. Por que fazer em background não
  resolveu?
- [ ] `ex07-heap` → `ex07-solucao`: heap no limite. Onde aparece o GC bloqueante?
- [ ] `ex08-tela-complexa` → `ex08-solucao`: abrir tela com weights aninhados. O tempo está no build ou no
  measure?
- [ ] `ex09-lista` → `ex09-solucao`: RecyclerView com `notifyDataSetChanged`. Quantos binds para mudar um item?
- [ ] `ex10-onstop` → `ex10-solucao`: `apply()` em massa e trocar de tela. Por que o tempo aparece no
  `activityStop`?
- [ ] `ex11-cpu-disputada` → `ex11-solucao`: threads do app disputando CPU. Quanto tempo o main thread passou
  Runnable?
- [ ] `ex12-baseline-profile`: Macrobenchmark com e sem perfil. Quanto o Baseline Profile reduz o custo do
  exercício 6?

## Baseline Profile (exercício 12)

O módulo [`benchmark/`](../benchmark/) mede o exercício 6 com código só interpretado/JIT e com código
pré-compilado pelo perfil. Com um aparelho físico (API 28+) conectado:

```
./gradlew :app:generateBaselineProfile
./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest
```

Compare a métrica de `Lab:HeavyService:registry` e o P90/P99 dos frames entre `CompilationMode.None` e
`Partial(BaselineProfileMode.Require)`. Os traces de cada iteração abrem no Perfetto.
