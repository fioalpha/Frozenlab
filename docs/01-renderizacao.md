# 1. Como o Android desenha a tela

Cada frame passa por um caminho fixo: o vsync acorda o app, o main thread grava o que mudou, o RenderThread
manda para a GPU e o SurfaceFlinger compõe a tela. Um frozen frame é qualquer frame em que esse caminho leva
mais de 700 ms.

Esta é a parte 1 de 3. A [parte 2](02-frozen-frames-e-perfetto.md) trata de frozen frames e do Perfetto, e a
[parte 3](03-laboratorio.md) do laboratório.

## O caminho de um frame

```mermaid
sequenceDiagram
    participant V as VSYNC
    participant M as Main thread
    participant R as RenderThread
    participant G as GPU
    participant S as SurfaceFlinger
    participant T as Tela

    V->>M: VSYNC-app
    Note over M: Choreographer#35;doFrame<br/>input · animation · traversal<br/>(grava display lists)
    M->>R: sync (syncFrameState)
    Note over R: DrawFrame<br/>upload de bitmaps · comandos GL/Vulkan
    R->>G: comandos + queueBuffer (fence)
    Note over G: rasteriza
    V->>S: VSYNC-sf
    G-->>S: buffer pronto (fence sinaliza)
    Note over S: latch · composição (HWC ou GPU)
    S->>T: present no vsync seguinte
```

O `doFrame` é onde a maioria dos frozen frames nasce: se o main thread atrasa, todas as etapas seguintes
atrasam junto.

## VSYNC e Choreographer

O vsync é o relógio de tudo: o app só começa um frame quando recebe um vsync, e só recebe quando pede.

**VSYNC.** O display gera o HW-VSYNC. O SurfaceFlinger não repassa esse sinal direto: um modelo
(`VsyncPredictor`, antes `DispSync`) prevê os próximos vsyncs e cria dois sinais com offsets diferentes.

- **VSYNC-app** acorda os apps para começarem um frame.
- **VSYNC-sf** acorda o SurfaceFlinger para compor.

O offset entre os dois define quanto tempo o app tem antes de o SF pegar o buffer. No Perfetto eles aparecem
como os counters `VSYNC-app` e `VSYNC-sf` no processo `surfaceflinger`. Um app parado não pede vsync, então
tela parada não gera frame.

**Choreographer.** O vsync chega ao app pelo `DisplayEventReceiver`, e o `Choreographer` posta uma mensagem
assíncrona no Looper do main thread. Quando você chama `invalidate()` ou `requestLayout()`, o
`ViewRootImpl.scheduleTraversals()` coloca uma **sync barrier** na fila: mensagens comuns ficam retidas e a do
vsync passa na frente. Mas se o main thread já está executando outra mensagem longa, o `doFrame` só começa
quando ela terminar. Essa é uma causa clássica de frozen frame que não aparece dentro do `doFrame`.

O slice `Choreographer#doFrame <vsyncId>` roda os callbacks nesta ordem:

1. **INPUT**: entrega dos eventos de toque em lote. Um `onClick` lento cai aqui.
2. **ANIMATION**: `ValueAnimator`, `postFrameCallback` e, no Compose, a recomposição (o `Recomposer` é dirigido
   pelo frame clock).
3. **INSETS_ANIMATION**: animações de insets e teclado.
4. **TRAVERSAL**: `ViewRootImpl.performTraversals()`, o coração do frame (próxima seção).
5. **COMMIT**: ajustes depois do frame, como corrigir o timestamp de um frame atrasado.

Quando o `doFrame` começa muito depois do vsync, o Choreographer pula frames e loga
`Skipped N frames! The application may be doing too much work on its main thread`. Um frozen frame a 60 Hz
equivale a mais de 42 frames pulados.

## Traversal e RenderThread

O main thread não desenha pixels: ele mede, posiciona e grava uma lista de comandos. Quem conversa com a GPU é
o RenderThread.

**Traversal**

- **measure**: cada View calcula o próprio tamanho. Hierarquias profundas, `LinearLayout` com `weight`
  aninhado e `RelativeLayout` fazem medições duplas, e o custo cresce de forma exponencial com a profundidade.
- **layout**: posiciona os filhos. A `RecyclerView` cria e liga itens aqui (`RV OnLayout`, `RV CreateView`,
  `RV OnBindView`). No Compose, aparece como `measureAndLayout`.
- **draw** (`Record View#draw()`): grava **display lists** (`RenderNode`), uma lista de comandos do tipo
  "desenhe este retângulo, este texto". É barato quando nada mudou, porque o HWUI reaproveita os RenderNodes
  que não foram invalidados.

No fim do draw, o main thread chama o `ThreadedRenderer`, que faz o **sync** com o RenderThread. O main thread
fica bloqueado até o `syncFrameState` terminar.

**RenderThread (HWUI)**

O slice principal é `DrawFrames <vsyncId>` (ou `DrawFrame`, conforme a versão):

1. **syncFrameState**: copia as display lists do main thread e faz o **upload de bitmaps** para a GPU
   (`Upload <w>x<h> Texture`). Um bitmap gigante aqui trava o RenderThread e também o main thread, que está
   esperando o sync.
2. **dequeueBuffer**: pega um buffer livre da `BufferQueue` (no Android 12+, `BLASTBufferQueue`). Se demorar,
   não há buffer livre: a GPU ou o SF estão atrasados.
3. **Emissão de comandos**: o Skia traduz as display lists para OpenGL ES ou Vulkan (`flush commands`).
   Compilar um shader na primeira vez que um efeito aparece é um custo clássico do primeiro frame.
4. **queueBuffer**: entrega o buffer ao SF com uma acquire fence. A GPU continua trabalhando em paralelo, e o
   SF só usa o buffer quando a fence sinaliza.

## GPU, SurfaceFlinger e FrameTimeline

O app entrega um buffer pronto, e o sistema decide quando ele aparece na tela.

No VSYNC-sf, o SurfaceFlinger:

1. **Latch**: escolhe o buffer mais recente pronto (fence sinalizada) de cada layer.
2. **Composição**: entrega as layers ao **HWC** (Hardware Composer). Se o HWC não consegue compor sozinho, o SF
   faz client composition na GPU, que é mais lento.
3. **Present**: o display mostra o frame no vsync seguinte, e a present fence marca o momento real em que ele
   apareceu.

**FrameTimeline (Android 12+).** Cada frame ganha um vsync id que liga o `doFrame`, o `DrawFrames`, o buffer e
a composição do SF. Para cada frame, o SF registra:

- **Expected Timeline**: quando o frame deveria começar e terminar (o prazo).
- **Actual Timeline**: quando ele realmente começou e foi apresentado, mais o **jank type**, que já diz de quem
  foi a culpa.

Esse é o ponto de partida de qualquer investigação de frozen frame, e a
[parte 2](02-frozen-frames-e-perfetto.md) começa por ele.
