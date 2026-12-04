# 2. Frozen frames e análise no Perfetto

Quase todo frozen frame é uma operação bloqueante pontual, e não trabalho demais por frame. A investigação no
Perfetto é um funil: quem é o culpado (app ou sistema), onde o tempo foi (antes ou dentro do `doFrame`, main
thread ou RenderThread) e por quê (executando ou esperando).

Pré-requisito: [parte 1, como o Android desenha a tela](01-renderizacao.md).

## O que é frozen frame e de onde vem

Frozen frame é o frame que leva mais de 700 ms para renderizar. Slow frame é o que passa de um vsync (16,6 ms a
60 Hz). Frozen frames aparecem sobretudo na inicialização e nas trocas de tela
([Android Developers](https://developer.android.com/topic/performance/vitals/jank)).

| Onde o tempo foi | Causas típicas |
| --- | --- |
| Main thread antes do `doFrame` (frame começa atrasado) | Primeiro frame de tela, `Application.onCreate` com SDKs, `inflate`, `VerifyClass`, trabalho pesado num `Handler.post` |
| Main thread dentro do `doFrame` | Measure exponencial, RecyclerView religando tudo, decode de bitmap, recomposição grande |
| Main thread esperando | Binder síncrono, lock contention, I/O (prefs, SQLite, arquivo), GC bloqueante, `QueuedWork.waitToFinish` no `onStop` |
| RenderThread / GPU | Upload de bitmap enorme, compilação de shader, `dequeueBuffer` longo |
| Sistema | SF atrasado, CPU disputada, throttling térmico |

O ranking completo, com as fontes de cada causa, está em
[principais causas e fontes](04-causas-e-fontes.md).

## Capturando o trace

Grave em build release (ou `profileable`), num aparelho de entrada, com as seções do seu app ligadas: sem
elas, um bloco de 800 ms aparece só como "Running", sem nome.

Opções de captura:

- **Perfetto UI** (ui.perfetto.dev): *Record new trace*, via WebUSB/adb.
- **Android Studio**: Profiler, *Capture System Activities*. Usa Perfetto por baixo e exporta o trace.
- **No aparelho**: Opções do desenvolvedor, *System Tracing*. Bom para algo intermitente, com *Long traces*.
- **Linha de comando**: neste projeto, `scripts/capture.sh` usa a config
  [`perfetto/frozenlab.pbtx`](../perfetto/frozenlab.pbtx).

Para o seu próprio app, a mesma config serve trocando `atrace_apps` pelo seu pacote:

```
cat config.pbtx | adb shell perfetto -c - --txt \
  -o /data/misc/perfetto-traces/frozen.perfetto-trace
adb pull /data/misc/perfetto-traces/frozen.perfetto-trace
```

- `atrace_apps` com o seu pacote libera as seções de `Trace.beginSection` / `androidx.tracing`.
- Para Compose, adicione `androidx.compose.runtime:runtime-tracing`: cada composable vira um slice.
- `proc_stats_poll_ms` dá os counters de memória (`mem.rss`, `mem.rss.anon`, `mem.swap`).
- Sem seções suficientes, ligue o callstack sampling (data source `linux.perf`, Android 12+, app profileable).

## Roteiro de investigação

```mermaid
sequenceDiagram
    participant Voce as Você
    participant TL as Actual Timeline
    participant M as Main thread
    participant R as RenderThread
    participant D as Dependência

    Voce->>TL: 1. listar frames acima de 700 ms
    TL-->>Voce: 2. jank type + vsync id
    Note over Voce,TL: Amarelo = SF ou sistema: pare aqui · vermelho = app: continue
    Voce->>M: 3. achar Choreographer#35;doFrame do vsync id
    M-->>Voce: 4. início vs Expected · duração
    Note over Voce,M: Começou atrasado: olhe os slices antes · doFrame longo: desça no filho mais longo
    Voce->>M: 5. ler o thread state
    M-->>Voce: Running · Runnable · D (I/O) · S (espera)
    M->>D: 6. se S: seguir o Waker, o binder ou o dono do lock
    D-->>Voce: 7. binder reply · o que o dono do lock fazia · I/O
    Note over Voce,R: Main thread sem culpa? Então o gargalo está no RenderThread ou na GPU
    Voce->>R: 8. achar DrawFrames do vsync id
    R-->>Voce: upload de bitmap · shader · dequeueBuffer longo
    Note over Voce,D: 9. Corrija e meça de novo (Macrobenchmark)
```

Setas cheias são ações suas no Perfetto, e as tracejadas são o que o trace responde. A dependência é quem
segurou o main thread: o `system_server` (binder), a thread dona do lock ou o kernel (I/O). Os passos 5 a 7
resolvem a maioria dos casos, porque quase sempre o main thread estava esperando, não processando.

## Thread state, dependências e SQL

O thread state diz se o tempo foi trabalho ou espera, e é onde a maioria dos frozen frames se resolve.

| Estado | Significado | Próximo passo |
| --- | --- | --- |
| Running | Executando código | Veja o core e a frequência; sem slices dentro, instrumente ou use callstack sampling |
| Runnable / Runnable (Preempted) | Quer rodar, sem CPU | Procure quem ocupa a CPU no mesmo intervalo |
| Uninterruptible Sleep (D) | I/O no kernel | Leia `blocked_function` (ex.: `filemap_fault`) |
| Sleeping (S) | Esperando lock, futex, binder | Clique no fim do sleep e siga o **Waker** |

Dependências para seguir:

- `binder transaction`: siga a seta de flow até o `binder reply` no processo servidor (geralmente
  `system_server`).
- `Lock contention on ... (owner tid: N)`: vá até a thread dona e veja o que ela fazia segurando o lock.
- Main thread esperando o sync: olhe o RenderThread no mesmo intervalo.

As consultas SQL prontas para a aba Query estão em [`perfetto/queries.sql`](../perfetto/queries.sql). As três
principais:

**Os maiores frames do app**

```sql
SELECT a.ts, a.dur / 1e6 AS dur_ms, a.name AS vsync_id,
       a.jank_type, a.present_type, p.name AS processo
FROM actual_frame_timeline_slice a
JOIN process_track t ON a.track_id = t.id
JOIN process p USING (upid)
WHERE p.name = 'com.example.frozenlab'
ORDER BY a.dur DESC
LIMIT 20;
```

Para só os frozen, acrescente `AND a.dur > 700e6`.

**Slices longos no main thread**

```sql
SELECT s.ts, s.dur / 1e6 AS dur_ms, s.name, s.depth
FROM slice s
JOIN thread_track tt ON s.track_id = tt.id
JOIN thread USING (utid)
JOIN process USING (upid)
WHERE process.name = 'com.example.frozenlab'
  AND thread.is_main_thread = 1
  AND s.dur > 50e6
ORDER BY s.dur DESC
LIMIT 50;
```

**Para onde foi o tempo do main thread numa janela**

```sql
SELECT ts.state, ts.io_wait, ts.blocked_function,
       SUM(ts.dur) / 1e6 AS total_ms
FROM thread_state ts
JOIN thread USING (utid)
JOIN process USING (upid)
WHERE process.name = 'com.example.frozenlab'
  AND thread.is_main_thread = 1
  AND ts.ts BETWEEN <inicio> AND <fim>
GROUP BY ts.state, ts.io_wait, ts.blocked_function
ORDER BY total_ms DESC;
```

"400 ms em S" quer dizer espera (binder ou lock), não código lento. "600 ms em Running" quer dizer CPU:
otimize ou tire do main thread.

## Casos especiais: memória, singletons e AndroidView

Alocar memória é barato no ART. O frozen vem do que acontece em volta da alocação: GC bloqueante, inicialização
pesada e Views recriadas.

**Memória e JSON grande** (exercícios 5 e 7 do [lab](03-laboratorio.md))

- Parse no main thread: CPU pura por centenas de ms. `body.string()` cria uma String enorme, e uma árvore
  `JSONObject` multiplica isso em objetos.
- Perto do limite do heap, a alocação espera o GC terminar: `GC: Wait For Completion` no main thread. No
  logcat, procure `WaitForGcToComplete`.
- Pressão de memória no sistema: o kernel descarta código mapeado e o main thread sofre page fault (estado D
  com `filemap_fault`, `kswapd` ativo).
- Correção: parse em streaming fora do main thread, adapters gerados em compilação, paginação e UI incremental.

**Singletons** (exercício 6)

- O primeiro acesso paga a inicialização inteira; se acontece num clique, o frame congela.
- `by lazy` (modo `SYNCHRONIZED`) e a inicialização de classe travam o main thread se outra thread está
  inicializando: Sleeping, com o Waker apontando a thread do warm-up.
- Singleton que só cresce (cache sem limite, leak) mantém o heap alto e alimenta o GC bloqueante.
- Correção: nada pesado em construtores, `Lazy<T>`/`Provider<T>` para dependências caras, warm-up cedo e a UI
  observando um estado em vez de bloquear.

**Compose com AndroidView**

- A `factory` roda na composição, no frame em que a tela aparece: uma View cara de criar (mapa, WebView,
  player) congela esse frame.
- Em lista lazy, sem `onReset` não nulo a View é descartada e recriada
  ([Views in Compose](https://developer.android.com/jetpack/compose/migrate/interoperability-apis/views-in-compose)).
- Trocar de aba ou navegar recria a View: mantenha-a na composição.
- `update` roda a cada recomposição que lê seus estados: mantenha-o leve.
- Para confirmar: com composition tracing, o custo da `factory` aparece dentro de `Compose:recompose` no
  primeiro frame da tela. Se só a primeira abertura congela, é inicialização ou código não compilado; se toda
  abertura congela, a View está sendo recriada.
