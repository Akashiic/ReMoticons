# ReMoticons: lista de sons (SFX) da roda de emotes e do menu "Organizar emotes"

Esta é a lista de todos os sons que o mod toca. O código já está pronto: cada som tem um nome de arquivo fixo, e
**o arquivo que você mandar com o nome certo substitui o atual**, um por um. Enquanto um som seu não chega, o mod segue
tocando o da versão "Eclipse" que já está lá, então dá para mandar aos poucos.

São **32 arquivos**: 11 sons únicos, 16 toques das fatias da roda e 5 toques de hover do editor.

## Regras que valem para todos os sons

1. **Formato de entrega:** **.ogg** (Ogg Vorbis), **mono**, **44,1 kHz**, qualidade **6 ou mais** (uns 160 kbps).
   Nada de MP3 ou WAV dentro do mod: o Minecraft 1.7.10 só toca .ogg.
   * Se for mais fácil, mande **WAV** (48 kHz ou 44,1 kHz, 24 bits ou float) e eu converto.
   * Mono, não estéreo: são sons de interface, e mono fica igual em qualquer fone e pesa metade.
2. **Nomes exatos**, tudo em minúsculas, como na tabela. O caminho no mod é
   `src/main/resources/assets/remoticons/sounds/eclipse/` (num resource pack, `assets/remoticons/sounds/eclipse/`).
3. **Começo:** o som começa **no primeiro milissegundo**. Sem silêncio antes (no máximo 5 ms), senão a interface parece
   atrasada. Um fade-in de 0,5 a 1 ms para não estalar.
4. **Fim:** cauda que morre sozinha até o silêncio, com um fade-out curto no final. **Nada cortado seco**, nada de
   loop, nada de silêncio sobrando no fim.
5. **Picos:** nenhum ponto cortado (clipping); pico real abaixo de **-1 dBTP** já no .ogg (o Vorbis sobe um pouco o
   pico, então deixe o WAV em -1,5 dB).
6. **Sem DC** (a forma de onda centrada no zero) e sem chiado ou ruído de fundo.
7. **Sem normalizar tudo igual.** Cada som tem o seu volume (tabela "Volumes" abaixo). O mod toca todos com o mesmo
   volume no código, então **o volume certo tem de estar no próprio arquivo**.
8. **Agudos domados:** sinos e cristais ficam ásperos rápido. Tire um pouco entre 3 e 7 kHz e corte acima de uns 12
   a 13 kHz. Os sons tocam muitas vezes por minuto e não podem cansar.
9. **Pouco reverb:** uma sala curta e clara, não uma catedral. A cauda de reverb conta dentro da duração.
10. **Licença:** o mod vai para um **modpack e servidor comerciais**. Só use o que permite uso comercial: biblioteca
    royalty-free com licença comercial, gravação sua, síntese sua, ou IA num plano pago que dê direito comercial
    (o plano gratuito do ElevenLabs, por exemplo, não dá). Guarde o recibo ou a licença de cada fonte e me mande a
    lista (som, de onde veio, licença), que eu registro no repositório.

## O clima

Um **antigo artefato celestial dado a um aventureiro numa jornada por outro mundo**: mármore branco, ouro, azul-noite,
estrelas, lua crescente e sol. Fantasia, aventura, élfico, mágico, elegante.

* **Pode:** sinos de cristal, celesta, glockenspiel, harpa, wind chimes, metal dourado, ar e brilho mágico, ressonância
  "sagrada" leve.
* **Evite:** clique genérico, botão do Minecraft, bipe, som de sistema operacional, cyberpunk, digital demais, onda
  senoidal pura, som infantil ou de desenho animado, agudo agressivo, grave de trailer, reverb longo.

### Assinatura (sugestão, se você quiser que tudo combine)

Hoje tudo está em **Ré maior / Ré lídio** (o Sol# dá a cor de "outro mundo"), com quintas, sextas, sus4 e oitavas:

* **Abrir a roda** sobe (Lá, Ré, Mi); **fechar a roda** responde descendo o mesmo motivo (Mi, Ré, Lá).
* **Salvar** resolve (Lá, Ré, Fá# sobre um Ré grave): é o som mais "realizado" de todos.
* As **fatias da roda** são notas vizinhas de uma escala, então passar rápido por elas soa como um arpejo, nunca como
  dissonância.

Não é obrigatório usar estas notas, mas **todos os sons que tocam em sequência precisam estar no mesmo tom**: abrir,
hover, usar e fechar; e no editor, hover, pegar, soltar e salvar.

## Volumes (o mais importante para soar bem no jogo)

Do mais discreto ao mais presente. A coluna "LUFS" é o **máximo momentâneo** (janela de 400 ms) de cada arquivo, que é
como eu medi os sons atuais; se o seu medidor não tiver isso, use a coluna "em relação ao hover da roda".

| Som | LUFS (máx. momentâneo) | Em relação ao hover da roda |
|---|---|---|
| hover do editor | -33 | -3,5 dB |
| hover da roda (fatias) | -29,5 | 0 (referência) |
| pegar emote, remover emote, sol do centro | -27 | +2,5 dB |
| cancelar, inválido, fechar a roda | -23 | +6,5 dB |
| soltar emote | -20 | +9,5 dB |
| usar emote | -18,5 | +11 dB |
| abrir editor, abrir roda | -17,5 / -17 | +12 dB |
| salvar | -15,5 | +14 dB (o mais expressivo) |

Para comparar com o jogo: no mesmo medidor, o clique de botão do Minecraft dá -24, o som de XP -18 e o de subir de
nível -13,5. O jogador ainda ajusta tudo pelo volume **Jogadores** do Minecraft e por `sound.volume` em
`config/remoticons.cfg`.

## O que o código já faz (para você não precisar resolver no som)

* Hover da roda: no máximo **um toque a cada 55 ms**; uma varredura rápida pelas 8 fatias dá uns 8 a 10 toques. No
  máximo **3 hovers soando juntos** (o mais velho é cortado), então a cauda deles pode ser curta.
* Hover do editor: no máximo um a cada 45 ms, **um por cartão ou botão** (não a cada quadro).
* Usar um emote toca **só** "usar" (não "fechar" junto). Entrar no editor toca **só** "abrir editor" (não "fechar a
  roda"). Salvar e cancelar cortam os hovers que ainda soam.
* Cada fatia alterna entre os seus dois toques (a, b); o hover do editor sorteia um diferente do anterior. Então
  **variação não pode ser só mudança de altura**: mude o timbre, o ataque, a mistura ou a cauda.

---

## Parte 1: a roda (segurar Z)

### 1.1 `wheel_open.ogg`: "Awakening of the Eclipse"

* **Quando:** a roda aparece (o jogador começou a segurar Z). Toca muito, toda vez que alguém usa um emote.
* **Duração:** 450 a 800 ms.
* **Clima:** o artefato despertando. Um brilho que **sobe**, 2 ou 3 notas (o motivo de abertura), harpa ou cristal,
  um sopro de ar mágico por baixo. Presente, mas sem fanfarra.
* **Volume:** -17 LUFS.

### 1.2 `wheel_hover_<fatia>_<a|b>.ogg`: "Starlight" (16 arquivos)

* **Quando:** o cursor entra numa fatia **que tem emote**. É o som que mais toca no mod inteiro.
* **Duração:** 60 a 150 ms (o atual tem 147 ms).
* **Arquivos:** `wheel_hover_0_a.ogg`, `wheel_hover_0_b.ogg`, `wheel_hover_1_a.ogg` ... até `wheel_hover_7_b.ogg`.
  A fatia 0 é a de cima, e a contagem segue no sentido horário.
* **Notas de hoje**, uma por fatia (pentatônica de Ré, que sobe e desce em volta da roda, então fatias vizinhas são
  notas vizinhas):

  | Fatia | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
  |---|---|---|---|---|---|---|---|---|
  | Nota | Ré6 | Mi6 | Fá#6 | Lá6 | Si6 | Lá6 | Fá#6 | Mi6 |

* **a e b:** a mesma nota em dois toques diferentes (por exemplo, "a" mais cristal e "b" mais celesta, ou ataques
  diferentes). As fatias 3 e 5 (e 2 e 6, 1 e 7) têm a mesma nota, então diferencie também o timbre entre elas.
* **Clima:** uma estrelinha que acende. Pequeno, limpo, sem cauda longa, sem ataque estalado.
* **Volume:** -29,5 LUFS (bem discreto).
* **Se quiser menos arquivos:** dá para mandar só 8 (um por fatia) ou até um só, e eu mudo o código para tocar em
  notas diferentes. Me avise qual dos dois.

### 1.3 `center_hover.ogg`: "Solar Whisper"

* **Quando:** o cursor chega ao botão do meio ("Editar roda").
* **Duração:** 120 a 250 ms.
* **Clima:** parente do hover das fatias, mas com caráter próprio: o **sol** no centro, mais quente e mais redondo
  (metal dourado, uma quinta suave), um sussurro.
* **Volume:** -26,5 LUFS.

### 1.4 `emote_use.ogg`: "Wish Granted"

* **Quando:** o jogador solta Z em cima de um emote (o emote é usado). A roda fecha junto, sem outro som.
* **Duração:** 220 a 450 ms.
* **Clima:** um desejo concedido. Confirmação clara e satisfatória: um acorde aberto (uma quinta) com um toque grave
  macio embaixo, um brilho que se espalha.
* **Volume:** -18,5 LUFS.

### 1.5 `wheel_close.ogg`: "Fading Moon"

* **Quando:** a roda fecha **sem** usar emote (Esc, botão direito, soltar Z no vazio ou no centro).
* **Duração:** 250 a 500 ms.
* **Clima:** a lua se apagando. A resposta do som de abrir: o mesmo motivo **descendo**, mais suave, sem tristeza e
  sem cara de erro.
* **Volume:** -22,5 LUFS.

## Parte 2: o menu "Organizar emotes"

### 2.1 `editor_open.ogg`: "Celestial Archive"

* **Quando:** o jogador clica no centro da roda e o editor abre (a roda some sem tocar o som de fechar).
* **Duração:** 500 a 900 ms.
* **Clima:** um arquivo celestial se abrindo: um arpejo de harpa que se espalha, cristais, talvez um "mecanismo"
  dourado leve (pequenos estalos de metal). O mais "cenário" de todos, mas curto.
* **Volume:** -17,5 LUFS.

### 2.2 `editor_hover_<n>.ogg`: "Tiny Constellation" (5 arquivos)

* **Quando:** o mouse entra num cartão de emote, no botão Salvar, no Cancelar ou no X.
* **Duração:** 50 a 110 ms.
* **Arquivos:** `editor_hover_0.ogg` a `editor_hover_4.ogg` (no mínimo 4; com 5 a repetição some). O mod sorteia um
  diferente do anterior.
* **Notas de hoje:** Ré, Fá#, Lá, Mi, Si (celesta, oitava 6).
* **Clima:** uma estrela minúscula. **Mais baixo e mais curto** que o hover da roda: o jogador passa por muitos
  cartões seguidos.
* **Volume:** -33 LUFS.

### 2.3 `editor_pickup.ogg`: "Floating Star"

* **Quando:** o jogador começa a arrastar um emote, ou clica num cartão para escolhê-lo.
* **Duração:** 120 a 250 ms.
* **Clima:** algo leve saindo do lugar e flutuando: um brilho que sobe um pouco, ar.
* **Volume:** -27 LUFS.

### 2.4 `editor_drop.ogg`: "Constellation Bound"

* **Quando:** o emote encaixa numa fatia (soltou o arraste em cima dela, ou clicou na fatia com um emote escolhido;
  também quando troca dois de lugar).
* **Duração:** 180 a 350 ms.
* **Clima:** o som **mais satisfatório** do editor: a estrela se prende à constelação. Um "encaixe" com corpo (um
  toque grave curto) e um acorde claro em cima.
* **Volume:** -20 LUFS.

### 2.5 `editor_remove.ogg`: "Stardust Return"

* **Quando:** um emote sai da roda (botão direito numa fatia, ou arrastar um emote da roda para fora dela).
* **Duração:** 150 a 300 ms.
* **Clima:** a estrela voltando a ser poeira: um brilho que desce e se desfaz. Neutro, não é erro.
* **Volume:** -26,5 LUFS.

### 2.6 `editor_invalid.ogg`: "Sealed Magic"

* **Quando:** uma ação que não vale (soltar um emote fora da roda, botão direito numa fatia vazia, clicar numa fatia
  vazia sem ter escolhido emote).
* **Duração:** 120 a 250 ms.
* **Clima:** magia selada: percebível, mas **sem alarme e sem buzina**. Um acorde suspenso abafado (som de "ainda
  não"), sem agudos.
* **Volume:** -23 LUFS.

### 2.7 `editor_save.ogg`: "Blessing of the Journey"

* **Quando:** o jogador clica em Salvar (o editor fecha).
* **Duração:** 550 a 950 ms.
* **Clima:** a bênção da jornada, a **resolução** de tudo: o motivo de 3 notas chegando em casa, quente, com um grave
  de base. O som mais expressivo do mod, sem virar fanfarra.
* **Volume:** -15,5 LUFS.

### 2.8 `editor_cancel.ogg`: "Returning Tide"

* **Quando:** Cancelar, o X ou Esc (o editor fecha sem salvar).
* **Duração:** 180 a 350 ms.
* **Clima:** a maré voltando: um intervalo suave que desce (hoje uma quarta, Lá para Mi). **Não é erro.**
* **Volume:** -23,5 LUFS.

---

## Resumo: os 32 arquivos

| # | Arquivo | Nome | Duração | LUFS |
|---|---|---|---|---|
| 1 | `wheel_open.ogg` | Awakening of the Eclipse | 450 a 800 ms | -17 |
| 2 a 17 | `wheel_hover_0_a.ogg` ... `wheel_hover_7_b.ogg` (16) | Starlight | 60 a 150 ms | -29,5 |
| 18 | `center_hover.ogg` | Solar Whisper | 120 a 250 ms | -26,5 |
| 19 | `emote_use.ogg` | Wish Granted | 220 a 450 ms | -18,5 |
| 20 | `wheel_close.ogg` | Fading Moon | 250 a 500 ms | -22,5 |
| 21 | `editor_open.ogg` | Celestial Archive | 500 a 900 ms | -17,5 |
| 22 a 26 | `editor_hover_0.ogg` ... `editor_hover_4.ogg` (5) | Tiny Constellation | 50 a 110 ms | -33 |
| 27 | `editor_pickup.ogg` | Floating Star | 120 a 250 ms | -27 |
| 28 | `editor_drop.ogg` | Constellation Bound | 180 a 350 ms | -20 |
| 29 | `editor_remove.ogg` | Stardust Return | 150 a 300 ms | -26,5 |
| 30 | `editor_invalid.ogg` | Sealed Magic | 120 a 250 ms | -23 |
| 31 | `editor_save.ogg` | Blessing of the Journey | 550 a 950 ms | -15,5 |
| 32 | `editor_cancel.ogg` | Returning Tide | 180 a 350 ms | -23,5 |

## Como testar antes de me mandar

Num resource pack, coloque os .ogg em `assets/remoticons/sounds/eclipse/` com os nomes acima, ative o pack e aperte
F3+T: o som novo substitui o do mod sem recompilar nada.

## Como me mandar

Um **.zip** com uma pasta `eclipse/` com os .ogg (ou os WAV, que eu converto), mais a lista de licenças (som, de onde
veio, licença). Se quiser, mande também os WAV originais sem perda, que eu guardo no repositório como master. Pode
mandar em partes. Se algum som precisar de outra duração ou de outro número de variações, me diga, que eu ajusto o
código.
