# Frozen frames no Android: principais causas e fontes

Pesquisa de referência do projeto (dezembro de 2026). Ela responde se os exercícios do
[lab](03-laboratorio.md) cobrem as causas reais de frozen frames e reúne as fontes para consulta.

## Resumo

Sim: o lab cobre as causas que as fontes oficiais mais citam (I/O, binder, lock, trabalho pesado no main
thread, bitmaps, GC/memória, inicialização pesada, tela complexa, `SharedPreferences.apply()` no `onStop`,
Baseline Profile e CPU disputada). Só Compose segue parcial, porque o lab usa Views.

- Frozen frames aparecem sobretudo na inicialização do app e nas trocas de tela, quando as views são infladas,
  medidas e desenhadas do zero ([Android Developers](https://developer.android.com/topic/performance/vitals/jank)).
- Em benchmark com 15 modelos de celular e 10 apps populares, menos de 1% dos frames lentos eram frozen, mas
  esses podiam levar vários segundos. As causas: UI complexa/carga de renderização (61%), I/O lento e binder
  (28%), atraso de agendamento de CPU (11%)
  ([estudo UMN/Xiaomi](https://www-users.cse.umn.edu/~fengqian/paper/android_nr_tmc23.pdf)).

## Principais causas

Doze causas aparecem de forma recorrente nas fontes. As cinco primeiras concentram a maioria dos frozen
frames: tela nova, inicialização e espera (I/O, binder, lock).

| # | Causa | Por que congela | Evidência |
| --- | --- | --- | --- |
| 1 | Primeiro frame de tela / startup | Views infladas, medidas e desenhadas do zero; no Compose, a composição inicial do `setContent` | [Slow rendering](https://developer.android.com/topic/performance/vitals/jank), [App startup](https://developer.android.com/topic/performance/vitals/launch-time) |
| 2 | Inicialização pesada (Application, singletons, SDKs, content providers) | Trabalho e estado que o app ainda não precisa, criados no main thread | [App startup](https://developer.android.com/topic/performance/vitals/launch-time) |
| 3 | I/O bloqueante no main thread (disco, banco, rede) | Thread parado esperando o armazenamento | [Diagnose ANRs](https://developer.android.com/topic/performance/anrs/diagnose-and-fix-anrs) |
| 4 | Binder síncrono lento | A maioria é rápida, mas a cauda longa é muito lenta; causa comum de travamento do UI thread | [Slow rendering](https://developer.android.com/topic/performance/vitals/jank), [Diagnose ANRs](https://developer.android.com/topic/performance/anrs/diagnose-and-fix-anrs) |
| 5 | Lock contention / esperar outra thread | Main thread aguardando lock; pode virar inversão de prioridade atrás de threads de background | [Diagnose ANRs](https://developer.android.com/topic/performance/anrs/diagnose-and-fix-anrs), [Perfetto case study](https://perfetto.dev/docs/case-studies/scheduling-blockages) |
| 6 | Trabalho demais no frame (UI complexa, renderização redundante, `notifyDataSetChanged`) | Measure/layout/bind de muitas views de uma vez; `RV FullInvalidate` religa todos os itens | [Slow rendering](https://developer.android.com/topic/performance/vitals/jank), [estudo UMN](https://www-users.cse.umn.edu/~fengqian/paper/android_nr_tmc23.pdf) |
| 7 | Bitmaps (decode/pintura no main, upload grande, VectorDrawable) | CPU no main thread; upload de textura no RenderThread no primeiro uso | [Slow rendering](https://developer.android.com/topic/performance/vitals/jank), [App startup](https://developer.android.com/topic/performance/vitals/launch-time) |
| 8 | GC e pressão de memória | GC disputa CPU com a renderização e, às vezes, bloqueia as threads do app | [Measurement examples](https://developer.android.com/topic/performance/performance-measurement-examples), [ART reference processing](https://android.googlesource.com/platform/art/+/android17-release/runtime/reference_processing_jank.md) |
| 9 | `SharedPreferences.apply()` + `QueuedWork.waitToFinish()` | O sistema espera, no main thread, as gravações pendentes ao pausar/parar Activity/Service | [AOSP](https://android.googlesource.com/platform/frameworks/base/+/333b8cb%5E%21/), [Gen Digital](https://www.gendigital.com/blog/insights/research/how-we-fought-with-anr-rate-in-android-vitals), [xckevin](https://xckevin.github.io/en/blog/android-sharedpreferences-datastore-deep-dive/) |
| 10 | Código interpretado/JIT (sem Baseline Profile) | Primeira execução de cada caminho é mais lenta; perfis aceleram cerca de 30% desde o 1º uso | [Baseline Profiles](https://developer.android.com/baselineprofiles) |
| 11 | Atraso de agendamento de CPU / sistema | Thread pronto sem CPU (cores LITTLE cheios, throttling) | [estudo UMN](https://www-users.cse.umn.edu/~fengqian/paper/android_nr_tmc23.pdf), [Jitter (AOSP)](https://source.android.com/docs/core/tests/debug/jank_jitter) |
| 12 | Compose: composição inicial e recomposições pesadas | Hierarquia profunda e cálculo pesado dentro de composables | [App startup](https://developer.android.com/topic/performance/vitals/launch-time), [Compose performance](https://developer.android.com/develop/ui/compose/performance) |

Caso real: a ShareChat achou criação de ViewHolders cara e trabalho pesado no bind (spans, decode de
BlurHash) no main thread, e moveu isso para background
([Android Developers](https://developer.android.com/stories/apps/sharechat)).

## Como cada causa aparece no Perfetto

O tempo do frame está sempre em um destes lugares: antes do `doFrame` (o frame começa atrasado), dentro dele,
no RenderThread, ou no sistema. O thread state diz se o tempo foi trabalho ou espera.

| Causa | Onde olhar | Sinal no trace |
| --- | --- | --- |
| Primeiro frame / startup | Main thread antes do `doFrame` | `activityStart`, `inflate`, `bindApplication`, `OpenDexFilesFromOat`, `VerifyClass`; métrica `Android App Startups` |
| Inicialização / singletons | Clique ou `onCreate` | Slice longo em Running; `<clinit>` no callstack sampling |
| I/O | Thread state | Uninterruptible Sleep (D) com `io_wait` e `blocked_function` |
| Binder | Main thread + flow | `binder transaction` em Sleeping, seta para `binder reply` no `system_server` |
| Lock | Main thread + Waker | `Lock contention on a monitor lock (owner tid: N)`, Sleeping, Waker = dono do lock |
| Trabalho demais no frame | Filhos do `doFrame` | `Layout`/`measure` longos, `RV FullInvalidate`, `RV OnBindView` acima de ~1 ms |
| Bitmaps | RenderThread | `Texture upload` / `Upload WxH Texture` dentro de `DrawFrame`; main esperando `syncFrameState` |
| GC / memória | `HeapTaskDaemon` + main | GCs frequentes; `GC: Wait For Completion` no main; counters de heap e RSS |
| `apply()` no `onPause`/`onStop` | Main thread na saída da tela | Espera dentro do lifecycle (`activityPause`/`activityStop`); `QueuedWork.waitToFinish` na stack |
| Sem Baseline Profile | Primeira execução | Mais Running nos mesmos slices; JIT ativo |
| Agendamento de CPU | Thread state + tracks de CPU | Runnable / Runnable (Preempted); cores e frequência no intervalo |
| Compose | Main thread | `Compose:recompose`, `Compose:layout`, `Compose:draw`; nomes de composables com composition tracing |

Android 12+: use as tracks Expected/Actual Timeline do FrameTimeline para achar o frame e o tipo de jank
([Perfetto](https://perfetto.dev/docs/data-sources/frametimeline)). O Android Studio mostra a mesma coisa em
Janky frames e exporta o trace para o Perfetto
([jank detection](https://developer.android.com/studio/profile/jank-detection)).

## Cobertura no lab

O lab cobre 11 das 12 causas; só Compose fica parcial.

| # | Causa | Exercícios (tags) | Cobertura |
| --- | --- | --- | --- |
| 1 | Primeiro frame de tela / startup | `ex08-tela-complexa` | Coberta |
| 2 | Inicialização pesada / singletons | `ex06-singleton` | Coberta |
| 3 | I/O no main thread | `ex02-trabalho-ou-espera`, `ex10-onstop` | Coberta |
| 4 | Binder síncrono | `ex02-trabalho-ou-espera` | Coberta |
| 5 | Lock contention | `ex03-quem-acordou`, `ex06-singleton` | Coberta |
| 6 | Trabalho demais no frame | `ex02-trabalho-ou-espera`, `ex08-tela-complexa`, `ex09-lista` | Coberta |
| 7 | Bitmaps | `ex04-bitmaps` | Coberta |
| 8 | GC e pressão de memória | `ex04-bitmaps`, `ex05-json`, `ex07-heap` | Coberta |
| 9 | `SharedPreferences.apply()` no `onStop` | `ex10-onstop` | Coberta |
| 10 | Código sem Baseline Profile | `ex12-baseline-profile` | Coberta (teste de build) |
| 11 | Atraso de agendamento de CPU | `ex11-cpu-disputada` | Coberta |
| 12 | Compose | — | Parcial: o lab só usa Views |

## Fontes

Oficiais (Android Developers / AOSP)

- [Slow rendering e Common sources of jank](https://developer.android.com/topic/performance/vitals/jank): definição de frozen, RecyclerView, layout, renderização, binder, GC.
- [Frozen frames](https://developer.android.com/topic/performance/vitals/frozen): limite de 700 ms e relação com slow frames e ANR.
- [App startup time](https://developer.android.com/topic/performance/vitals/launch-time): inicialização pesada, primeiro frame, Compose.
- [Diagnose and fix ANRs](https://developer.android.com/topic/performance/anrs/diagnose-and-fix-anrs): binder, I/O, lock, frame caro.
- [Examples of performance measurement](https://developer.android.com/topic/performance/performance-measurement-examples): monitor contention, binder, GC e I/O no startup.
- [UI jank detection (Android Studio)](https://developer.android.com/studio/profile/jank-detection): Janky frames e exportação para o Perfetto.
- [Baseline Profiles](https://developer.android.com/baselineprofiles): AOT dos caminhos críticos.
- [Jetpack Compose performance](https://developer.android.com/develop/ui/compose/performance) e [codelab de performance no Compose](https://developer.android.com/codelabs/jetpack-compose-performance).
- [Views in Compose](https://developer.android.com/jetpack/compose/migrate/interoperability-apis/views-in-compose): `AndroidView` com `onReset` em listas lazy.
- [Identify jitter-related jank (AOSP)](https://source.android.com/docs/core/tests/debug/jank_jitter): atrasos de agendamento.
- [Jank introduced by ART reference processing](https://android.googlesource.com/platform/art/+/android17-release/runtime/reference_processing_jank.md): quando o GC bloqueia as threads do app.
- [Commit AOSP: `QueuedWork.waitToFinish()` em `onPause`](https://android.googlesource.com/platform/frameworks/base/+/333b8cb%5E%21/).
- [Case study: Debug an ANR (ProfilingManager)](https://developer.android.com/topic/performance/tracing/profiling-manager/debugging-anr-example).

Perfetto

- [Android Jank detection with FrameTimeline](https://perfetto.dev/docs/data-sources/frametimeline): cores e tipos de jank.
- [Debugging scheduling blockages](https://perfetto.dev/docs/case-studies/scheduling-blockages): lock contention e inversão de prioridade no SystemUI.

Pesquisa e casos reais

- [Estudo UMN/Xiaomi sobre responsividade no Android (IEEE TMC 2023)](https://www-users.cse.umn.edu/~fengqian/paper/android_nr_tmc23.pdf): prevalência e causas de slow/frozen frames.
- [ShareChat: jank no feed](https://developer.android.com/stories/apps/sharechat).
- [Gen Digital (Avast): ANRs e `apply()`](https://www.gendigital.com/blog/insights/research/how-we-fought-with-anr-rate-in-android-vitals).
- [SharedPreferences x DataStore (xckevin)](https://xckevin.github.io/en/blog/android-sharedpreferences-datastore-deep-dive/).
