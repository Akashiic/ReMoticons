# SFX "Eclipse" do ReMoticons: relatório

Identidade sonora: **um antigo artefato celestial dado a um aventureiro na sua jornada por outro mundo**. Mármore
branco, molduras de ouro, azul-marinho, estrelas, lua crescente e sol. Tudo foi composto e sintetizado do zero, em
código, neste repositório: não há sample, SoundFont, biblioteca de sons nem som gerado por IA (ver `LICENSES.md`).

## O que há aqui

| Arquivo | Para quê |
|---|---|
| `dsp.py` | o motor: instrumentos modais (cristal, glockenspiel, celesta, wind chime, metal dourado, taça), harpa por Karplus-Strong, "ar" (ruído moldado), poeira de estrelas (grãos), sala curta própria, filtros |
| `effects.py` | as composições: cada efeito, nas direções A, B, C e a final F |
| `master.py` | masterização por som (EQ, shelf, compressor leve, ganho por loudness, limitador, cortes e fades) e as medições |
| `build.py` | gera tudo: os OGG do mod, os masters WAV, o `sounds.json`, as direções e o `REPORT.json` |
| `demo_page.py` | a página HTML de demonstração (autossuficiente, com os sons e as texturas embutidos) |
| `masters/` | masters sem perdas: WAV 48 kHz, float 32 bits, mono |
| `REPORT.json` | as medições de cada arquivo final, depois do Vorbis |

Para refazer (Python 3 com numpy, scipy, soundfile, pedalboard; ffmpeg com libvorbis):

```bash
cd art/sfx/eclipse
python3 build.py /tmp/eclipse_out              # sons do mod, masters, sounds.json, direções, REPORT.json
python3 demo_page.py /tmp/eclipse_out [prévia.ogg]   # a página
```

A geração é determinística (a semente de cada som vem do nome dele).

## A assinatura harmônica

Tudo em **Ré maior / Ré lídio** (o Sol# do lídio é a cor de "outro mundo"), com quintas, sextas, sus4 e oitavas.

* **Abrir a roda**: Lá5, Ré6, Mi6, subindo (a pergunta).
* **Fechar a roda**: Mi6, Ré6, Lá5, o mesmo motivo descendo (a resposta).
* **Salvar**: Lá5, Ré6, Fá#6 sobre um Ré grave (a resolução, com a terça que o abrir não tinha).
* **Usar emote**: a quinta Ré6+Lá6 com um toque grave de veludo.
* **Fatias da roda**: Ré6 Mi6 Fá#6 Lá6 Si6 Lá6 Fá#6 Mi6 (pentatônica de Ré, em volta da roda). Fatias vizinhas são
  notas vizinhas, então uma varredura rápida soa como um arpejo, sem dissonância. Cada fatia tem **dois toques** (a, b)
  feitos com outra mistura de cristal e celesta, outro ataque e outra cauda: não são só mudança de altura. O mod
  alterna entre eles, então a mesma fatia nunca repete o mesmo arquivo seguido.
* **Editor, hover**: cinco toques de celesta (Ré, Fá#, Lá, Mi, Si), mais baixos e mais curtos que os da roda; o mod
  sorteia um diferente do anterior.
* **Cancelar**: uma quarta de celesta caindo (Lá5 para Mi5), macia, sem cara de erro.
* **Inválido**: um sus4 abafado (Ré5+Sol5, filtrado em 1,9 kHz), "magia selada", sem alarme.

## Como foi escolhido

Os efeitos principais (abrir, fechar, usar, abrir editor, salvar) foram feitos em três direções, que estão no ZIP em
`direcoes/` e na página:

* **A, Celestial**: cristal e sala mais aberta; o mais etéreo.
* **B, Jornada do aventureiro**: harpa e celesta na frente; o mais quente.
* **C, Eclipse arcano**: taça e metal dourado; o mais grave e misterioso.

A **final (F)** pega a harpa de B, o brilho de cristal de A e o corpo dourado de C, com caudas mais curtas que as três.

## Medições dos arquivos finais (OGG decodificado)

Loudness = máximo momentâneo (BS.1770, janela de 400 ms). True peak com sobreamostragem 4x. "Ar" = energia acima de
8 kHz em relação ao total.

| Arquivo | Nome | Duração | LUFS | True peak (dBTP) | Ar >8 kHz (dB) |
|---|---|---|---|---|---|
| `wheel_open` | Awakening of the Eclipse | 797 ms | -17.0 | -6.8 | -32.9 |
| `wheel_close` | Fading Moon | 497 ms | -22.5 | -10.3 | -32.2 |
| `emote_use` | Wish Granted | 447 ms | -18.5 | -5.8 | -43.4 |
| `center_hover` | Solar Whisper | 247 ms | -26.6 | -13.4 | -56.9 |
| `editor_open` | Celestial Archive | 900 ms | -17.5 | -6.4 | -25.0 |
| `editor_pickup` | Floating Star | 247 ms | -27.1 | -14.9 | -34.8 |
| `editor_drop` | Constellation Bound | 347 ms | -20.2 | -8.1 | -49.1 |
| `editor_save` | Blessing of the Journey | 947 ms | -15.5 | -5.9 | -32.6 |
| `editor_cancel` | Returning Tide | 347 ms | -23.7 | -10.8 | -42.3 |
| `editor_remove` | Stardust Return | 297 ms | -26.6 | -13.7 | -32.5 |
| `editor_invalid` | Sealed Magic | 250 ms | -23.0 | -6.2 | -89.1 |
| `wheel_hover_*` (16) | Starlight | 147 ms | -30.0 a -29.0 | até -9.9 | até -35.7 |
| `editor_hover_*` (5) | Tiny Constellation | 107 a 110 ms | -33.1 a -32.5 | até -17.5 | até -66.8 |

Hierarquia (do mais discreto ao mais presente): hover do editor < hover da roda < pegar ≈ remover ≈ sol do centro <
fechar ≈ inválido ≈ cancelar < soltar < usar < abrir editor ≈ abrir roda < salvar. Para comparar: no mesmo medidor o
clique de botão do Minecraft dá -24 LUFS a volume cheio, o som de XP -17,8 e o de subir de nível -13,5.

Verificado em todos os 32 arquivos (o `build.py` falha se algum não passar):

* duração dentro da faixa do briefing;
* nenhuma amostra cortada, true peak abaixo de -1 dBTP depois do Vorbis;
* sem DC;
* início limpo (o primeiro ms abaixo de -20 dBFS, sem silêncio antes) e fim limpo (os últimos 5 ms abaixo de -50 dBFS);
* agudos domados (ar acima de 8 kHz abaixo de -20 dB; o mais alto é `editor_open`, -25 dB, pelos estalinhos do
  mecanismo dourado);
* mono, 44,1 kHz, Vorbis q6.

## No jogo

* `client/Sfx` toca tudo do lado do cliente (nenhum pacote de rede), sem síntese em tempo real: só os OGG.
* Categoria do Minecraft: **Jogadores** (multiplicada pelo volume geral e pelo de Jogadores). No mod:
  `config/remoticons.cfg`, `sound.volume` (0 a 1) e `sound.enabled` (desliga todos).
* Hover da roda: no máximo um toque a cada 55 ms; um hover dentro desse intervalo fica pendente e só toca se o cursor
  ainda estiver na fatia. No máximo 3 toques soando ao mesmo tempo (o mais velho é cortado).
* Hover do editor: no máximo um a cada 45 ms, um por cartão ou botão (não a cada quadro).
* Um mesmo som pedido duas vezes em 30 ms toca uma vez só.
* Sem empilhar: usar um emote toca só "usar" (não "fechar" junto); entrar no editor toca só "abrir editor" (não
  "fechar roda" nem "confirmar"); salvar e cancelar cortam os hovers que ainda soam.

### Teste feito no cliente de desenvolvimento

Um roteiro temporário (fora do commit) dirigiu as telas reais com o mouse: abrir a roda, varrer as 8 fatias rápido,
parar numa, soltar (usar), abrir de novo, passar no centro, entrar no editor, passar por cartões, arrastar e soltar
dois emotes, soltar um fora (inválido), remover com o botão direito, salvar, abrir e fechar a roda, entrar no editor
e cancelar. O áudio que o próprio OpenAL do jogo tocou foi gravado num WAV (driver "wave" do OpenAL Soft).

* Todos os passos rodaram sem erro e cada som apareceu na gravação no momento do seu evento.
* Na varredura rápida, os toques de fatia vieram espaçados de 55 a 140 ms, como manda o cooldown.
* Essa gravação, cortada na sessão, é a **prévia** (`previa-sessao-eclipse.ogg` / `.mp3`): é o jogo tocando, não uma
  montagem.

## Limitações (com honestidade)

* **Eu não consigo ouvir áudio.** Nada aqui foi "aprovado de ouvido" por mim. A escolha e o acabamento foram feitos
  por teoria (harmonia, envelopes, timbres modais), por medições (loudness, picos, espectro, espectrograma, energia
  nas bordas) e pela gravação da saída do próprio jogo. **A aprovação artística é sua.**
* O equilíbrio de volume foi medido contra os sons do Minecraft vanilla; com o resto do TEOF está **a verificar**.
* O teste foi no cliente de desenvolvimento (sem os 215 mods do TEOF); no modpack, **a verificar**.
* Se algum som ficar alto ou baixo demais, o alvo de loudness de cada um está em `build.py` (`SOUNDS`); mudar o número
  e rodar `build.py` de novo refaz tudo.
