# ReMoticons: lista de assets da roda de emotes e do menu "Organizar emotes"

> **Os tamanhos deste documento foram substituídos pelos de [`ASSETS-HD.md`](ASSETS-HD.md)** (arte @6x, as abas
> Meus Emotes / Emotes, cadeado e prévia). O resto (o que cada peça é, estilo, cores) continua valendo.

Esta é a lista do que desenhar para as telas da imagem de referência (a roda que abre segurando **Z** e o menu
**Organizar emotes**). O código já está pronto e **já funciona sem nenhuma destas imagens**: cada peça que falta é
desenhada pelo próprio mod com formas simples nas cores do design. Assim que um arquivo com o nome certo entra na pasta
certa, ele substitui o desenho do código, peça por peça. Dá para mandar aos poucos.

## Regras que valem para todas as imagens

1. **Formato:** PNG de 32 bits (RGBA), com fundo **transparente** onde não há desenho. Nada de JPG.
2. **Tamanho em "2x":** todas as medidas abaixo estão em pixels da imagem, e o mod desenha cada pixel da imagem como
   **meio pixel da interface**. Na escala de interface "Normal" (2) do Minecraft isso dá 1 pixel da imagem = 1 pixel da
   tela, nítido. Não mude os tamanhos: o código conta com eles.
3. **Potência de 2:** os lados são 32, 64, 128, 256 ou 512 (o Minecraft 1.7.10 lida melhor assim). Onde a lista diz
   96x32 ou 192x40, é de propósito e funciona.
4. **Sem texto dentro das imagens.** Todo texto ("Dançar", "Editar roda", "Salvar", "Solte Z para usar"...) é escrito
   pelo mod, nas línguas do jogo (português e inglês). Se o texto estiver na imagem, ele aparece duas vezes.
5. **Nomes exatos**, tudo em minúsculas, como na lista. O caminho é sempre a partir de
   `src/main/resources/assets/remoticons/textures/gui/` (ou, num resource pack, `assets/remoticons/textures/gui/`).
6. **Cores do design** (as mesmas que o código usa quando falta a imagem):

   | Nome | Hex | Onde |
   |---|---|---|
   | Azul-noite | `#16203F` | fatia destacada, centro, barra de título, botão Salvar |
   | Azul-noite claro | `#2A3A72` | brilho do azul, hover |
   | Dourado | `#E9BE58` | molduras, lua, estrelinhas, separadores |
   | Dourado escuro | `#9C7222` | sombra das molduras |
   | Creme (mármore) | `#F6F0E6` | fatias, painéis, cartões |
   | Creme sombra | `#E2D6C1` | veios e sombra do mármore |
   | Texto escuro | `#1B2448` | nomes nas fatias e nos cartões |
   | Texto claro | `#F8EBC4` | texto sobre o azul |

7. **"Nove fatias" (9-slice):** as peças marcadas assim são caixas que o mod estica para qualquer tamanho. Ele corta a
   imagem em 9 partes: os 4 **cantos** ficam do tamanho original, as 4 **bordas** esticam num sentido e o **miolo**
   estica nos dois. Por isso: desenhe os cantos (com os ornamentos) dentro da medida de canto indicada, e deixe as bordas
   e o miolo **uniformes** (sem desenho que fique estranho esticado; o veio do mármore pode, se for suave).

## Qualidade, arquivo-fonte e camadas

* **Entrega final:** só os PNGs da lista, já no tamanho final e já recortados. O mod não lê PSD, camadas nem pastas
  extras.
* **Arquivo-fonte (guarde e, se puder, mande junto num .zip à parte):** um `.psd`, `.kra` (Krita) ou `.afphoto` por
  grupo (`roda`, `editor`, `emotes`), desenhado em **4x** (o dobro da entrega; por exemplo a base da roda em
  1024 x 1024). Assim dá para refazer em outra resolução sem redesenhar.
* **Camadas que eu sugiro no fonte** (os nomes ajudam se eu precisar mexer depois):
  * `sombra` (separada, para eu poder tirar se ficar pesada no jogo);
  * `moldura` (o dourado, com o brilho em camada de cima `moldura_brilho`);
  * `marmore` (o fundo creme, com `marmore_veios` por cima);
  * `ornamentos` (estrelinhas, lua);
  * `guias` (círculos dos raios 91, 96, 226, 240, as linhas das 8 fatias): **escondida** na exportação.
* **Exportação:** PNG 32 bits, sem perda, **sem** "otimizar para web" que reduza cores (nada de PNG de 8 bits/paleta,
  ele estraga o degradê do dourado e o brilho). Perfil de cor **sRGB**. Alfa "reto" (não pré-multiplicado), que é o
  padrão do Photoshop, Krita e Aseprite.
* **Bordas:** antialias normal (bordas suaves). O mod desenha as texturas com filtro suave, então não precisa ser pixel
  art. Se preferir pixel art, me avise que eu troco o filtro para "nítido".
* **Transparência:** onde for transparente, deixe 100% transparente (alfa 0), sem "sujeira" de pixel quase invisível
  em volta, que aparece como contorno escuro no jogo.
* **Peças, não telas inteiras:** cada item da lista é uma peça separada; não mande a tela montada como uma imagem só.
  As peças marcadas como 9-slice são exatamente uma caixa só (canto + borda + miolo), não a caixa já no tamanho da tela.

---

## Parte 1: a roda (`wheel/`)

A roda é montada em camadas, de baixo para cima: base, fatia destacada, lua, ícones e nomes (do mod), centro.

### 1.1 `wheel/base.png`: a roda inteira, sem destaque

* **Tamanho:** 512 x 512.
* **Centro da roda:** exatamente no pixel (256, 256).
* **Medidas a partir do centro** (são as que o código usa para encaixar o resto; respeite-as):
  * borda de fora da moldura dourada: **raio 240**;
  * moldura dourada: do raio **226** ao **240** (com filete escuro por fora e por dentro, como na imagem);
  * as **8 fatias de mármore creme**: do raio **96** ao **226**;
  * anel dourado em volta do centro: do raio **91** ao **96**;
  * **miolo** (raio menor que 91): **transparente** (ali entra o botão do centro, peça 1.5).
* **Fatias:** 8, de 45 graus cada. A fatia 1 fica **em cima** (centrada no "meio-dia", de -22,5° a +22,5°); as outras
  seguem no sentido do relógio. Separadores dourados finos (uns 3 px) entre elas, do raio 96 ao 226.
* **Ornamentos:** as estrelinhas de 4 pontas na moldura, à **direita**, à **esquerda** e **embaixo** (centradas no raio
  240, uns 36 px de altura). **Não** desenhe a lua de cima aqui (é a peça 1.3).
* **Sombra:** se quiser uma sombra suave em volta, ela cabe entre o raio 240 e 256.
* **Mármore:** veios suaves, claros. As fatias ficam atrás de texto escuro e ícone escuro, então nada de contraste forte.

### 1.2 `wheel/slice_hover.png` e `wheel/slice_drop.png`: a fatia destacada

* **Tamanho:** 512 x 512, **mesma tela e mesmo centro (256, 256) da base**.
* Desenhe **só a fatia de cima** (de -22,5° a +22,5°, do raio 96 ao 226); todo o resto transparente. O mod gira a imagem
  para a fatia que estiver sob o mouse.
* `slice_hover.png`: a fatia **azul-noite** com estrelinhas douradas (a fatia "Dançar" da imagem 1). O ícone e o nome
  são desenhados por cima pelo mod, em cor clara.
* `slice_drop.png`: a fatia azul-noite com **contorno tracejado dourado** (a fatia de cima da imagem 3, onde o emote vai
  cair). A **seta para baixo** é a peça 2.13 (separada, porque o mod a faz pulsar).

### 1.3 `wheel/moon.png`: a lua no topo da roda

* **Tamanho:** 64 x 64. Lua crescente dourada, centralizada na imagem, sobre fundo transparente.
* O mod põe o centro desta imagem **em cima da borda de fora da roda, no topo**, e a desenha com cerca de um quarto do
  raio da roda de lado.

### 1.4 `wheel/center.png` e `wheel/center_hover.png`: o botão do meio

* **Tamanho:** 256 x 256, **centro em (128, 128)**.
* **Disco do botão:** raio **100** (azul-noite com moldura dourada fina na borda). Do raio 100 ao 128 fica espaço livre.
* `center.png`: o disco normal, sem brilho em volta (raio 100 a 128 transparente).
* `center_hover.png`: o mesmo disco, um pouco mais claro, com o **brilho dourado** em volta (o halo da imagem 2), que
  pode ocupar do raio 100 ao 128.
* **Sem o ícone e sem o texto**: o ícone é a peça 1.5 e "Editar roda" é escrito pelo mod.
* No editor, o mesmo `center.png` é o fundo atrás do boneco do jogador.

### 1.5 `wheel/center_icon.png`: o ícone "Editar roda"

* **Tamanho:** 128 x 128. O sol dourado com os três controles deslizantes (as "barrinhas") no meio, como na imagem.
* Fica centrado no botão, um pouco acima do meio (o texto "Editar roda" vai embaixo dele). Deixe uns 8 px de margem.

### 1.6 `wheel/hint.png`: as etiquetas "Segure para escolher" / "Solte Z para usar" / "Clique para editar"

* **Tamanho:** 64 x 24. **9-slice, canto de 8 px.**
* Caixa azul-noite (pode ser levemente translúcida, uns 90%) com moldura dourada e cantos arredondados.
* O mod estica para a largura do texto e escreve o texto e a tecla por cima.

### 1.7 `wheel/key.png`: a "tecla" (o **Z** dentro das etiquetas)

* **Tamanho:** 24 x 24. **9-slice, canto de 6 px.**
* Teclinha azul-noite com borda dourada. A letra é escrita pelo mod (a tecla pode ser trocada nos Controles, então a
  letra não pode estar na imagem).

---

## Parte 2: o menu "Organizar emotes" (`editor/`)

### 2.1 `editor/window.png`: a janela inteira

* **Tamanho:** 128 x 128. **9-slice, canto de 32 px.**
* O fundo de mármore creme com a moldura dourada de fora, cantos arredondados.

### 2.2 `editor/title_bar.png`: a barra de título

* **Tamanho:** 128 x 40. **9-slice, canto de 16 px.**
* Faixa azul-noite com filete dourado em volta. Só a faixa: "Organizar emotes", estrelinhas, lua e X são peças
  separadas.

### 2.3 `editor/title_moon.png`: o ornamento do meio da barra de título

* **Tamanho:** 192 x 40. A lua crescente dourada com os raios saindo para os dois lados, centrada, fundo transparente.

### 2.4 `editor/sparkle.png`: a estrelinha de 4 pontas

* **Tamanho:** 32 x 32. Dourada, centrada. Usada no título (à esquerda do texto e perto do X).

### 2.5 `editor/section.png`: os dois quadros de dentro ("Minha roda" e "Meus emotes")

* **Tamanho:** 64 x 64. **9-slice, canto de 16 px.**
* Mármore mais claro que a janela, com filete dourado fino e cantos arredondados. O título de cada quadro é escrito pelo
  mod.

### 2.6 `editor/close.png` e `editor/close_hover.png`: o X de fechar

* **Tamanho:** 32 x 32 cada. X dourado; na versão `_hover`, mais claro ou com brilho.

### 2.7 `editor/search.png`: o campo "Buscar emote"

* **Tamanho:** 64 x 24. **9-slice, canto de 10 px.**
* Campo claro, bem arredondado (formato de pílula), com borda dourada clara. Deixe o lado esquerdo **liso**: a lupa é a
  peça 2.8 e o texto é do mod.

### 2.8 `editor/search_icon.png`: a lupa

* **Tamanho:** 32 x 32. Lupa cinza-azulada (`#7A7F92` ou parecido), centrada.

### 2.9 `editor/tile.png`, `editor/tile_hover.png`, `editor/tile_selected.png`: os cartões dos emotes

* **Tamanho:** 64 x 64 cada. **9-slice, canto de 12 px.**
* `tile.png`: cartão creme com moldura dourada fina e cantos arredondados (como "Pensar", "Acenar"...).
* `tile_hover.png`: o mesmo com a moldura mais forte (mouse em cima).
* `tile_selected.png`: o cartão escolhido, com a moldura dourada grossa e o **brilho** em volta (o cartão "Rir" da
  imagem 3). Como é 9-slice, deixe o brilho dentro da medida do canto (12 px).
* Ícone e nome são desenhados pelo mod por cima.

### 2.10 `editor/button_light.png` e `editor/button_light_hover.png`: o botão **Cancelar**

* **Tamanho:** 96 x 32 cada. **9-slice, canto de 12 px.**
* Botão creme com moldura dourada; `_hover` um pouco mais claro/brilhante. Sem texto.

### 2.11 `editor/button_dark.png` e `editor/button_dark_hover.png`: o botão **Salvar**

* **Tamanho:** 96 x 32 cada. **9-slice, canto de 12 px.**
* Botão azul-noite com moldura dourada; `_hover` mais claro. Sem texto.

### 2.12 `editor/mouse.png`: o mouse do rodapé ("Arraste um emote para a roda")

* **Tamanho:** 32 x 32. Mouse em contorno azul-noite, centrado (o mod desenha a 10 x 14 da interface, então ele pode ser
  mais alto que largo dentro do quadrado).

### 2.13 `editor/drop_arrow.png`: a seta de "solte aqui"

* **Tamanho:** 32 x 32. Seta dourada apontando **para baixo**, centrada. O mod a gira junto com a fatia e a faz pulsar.

### 2.14 (opcional) `editor/scrollbar.png`

* Reservado para a barra de rolagem da lista de emotes, quando houver mais emotes do que cabem. Por enquanto o mod
  desenha uma barrinha dourada fina; se quiser uma arte própria, me avise e eu ligo esta peça.

---

## Parte 3: os ícones dos emotes (`emotes/`)

* **Tamanho:** 64 x 64 cada, fundo transparente.
* **Cor: BRANCO puro** (`#FFFFFF`), silhueta chapada. **Importante:** o mod pinta o ícone na hora: azul-noite nas fatias
  e cartões creme, e claro na fatia azul destacada. Se o ícone vier azul, ele não consegue clarear na fatia destacada.
* Estilo da imagem: bonequinho de Minecraft em silhueta, com os tracinhos de movimento quando fizer sentido.
* Deixe uns 4 px de margem em volta.
* Um arquivo por emote, com o **id** em inglês como nome:

  | Arquivo | Nome no jogo | O que mostra |
  |---|---|---|
  | `emotes/dance.png` | Dançar | braços para cima, pernas abertas |
  | `emotes/clap.png` | Aplaudir | mãos juntas na frente do peito |
  | `emotes/no.png` | Não | uma mão erguida, cabeça de lado |
  | `emotes/cheer.png` | Comemorar | os dois braços para cima |
  | `emotes/lie.png` | Deitar | boneco deitado de lado |
  | `emotes/sit.png` | Sentar | boneco sentado, de frente |
  | `emotes/yes.png` | Sim | polegar para cima |
  | `emotes/wave.png` | Acenar | um braço erguido acenando |
  | `emotes/laugh.png` | Rir | mão na barriga, tracinhos de riso |
  | `emotes/think.png` | Pensar | mão no queixo |
  | `emotes/jump.png` | Pular | braços e pernas abertos no ar, tracinhos embaixo |
  | `emotes/spin.png` | Girar | boneco com o anel de giro em volta |
  | `emotes/victory.png` | Vitória | braços para cima com raios em volta |

* **Emotes novos:** para cada emote que for criado depois, um ícone igual, com o id dele. Me diga o id e o nome em
  português e inglês, que eu registro.

---

## Parte 4 (opcional, para depois)

* **Fonte com serifa:** a imagem usa uma fonte com serifa nos títulos e nomes. No 1.7.10 isso pede uma fonte em imagem
  própria (um "font sheet"); dá para fazer, mas é uma etapa à parte. Por enquanto os textos usam a fonte do Minecraft.
  Se quiser, mande a fonte (arquivo .ttf/.otf com licença que permita usar) e eu preparo.
* **Sons:** a lista completa (arquivos, durações, variações, clima, volumes e formato) está em `docs/SFX.md`.

---

## Parte 5: animações dos emotes

**Por padrão eu faço as animações.** Você não precisa mandar nada desta parte: escrevo cada emote em código, no
formato abaixo, e te mostro em vídeo/captura para aprovar. Se quiser animar algum você mesmo (ou mudar um que eu fiz),
siga este formato que ele entra direto.

### O que já fica certo, sem arte

* **Animações das telas** (a roda abrindo, a fatia brilhando, as estrelinhas piscando, o cartão pulsando, a seta de
  "solte aqui") são feitas em código. Não mande sprite sheet nem GIF para elas.

### Formato das animações de emote (se você for fazer alguma)

* **Programa:** Blockbench, projeto do tipo **"Bedrock Entity"** (ou "Generic Model"). Abra o modelo-base
  [`docs/emote-rig/remoticons_player.geo.json`](emote-rig/remoticons_player.geo.json) (*File > Open*): é o jogador
  padrão (64 x 64, braços largos "Steve") já com os ossos, os pivôs e a hierarquia abaixo. O mod aplica a mesma
  animação nos braços finos ("Alex") e nos modelos do 3D Futura Engine (a anatomia do Yes Steve Model; detalhes em
  [`ANATOMIA.md`](ANATOMIA.md)).
* **Ossos (bones), com estes nomes exatos**, pivôs nos lugares do jogador do Minecraft:

  | Osso | Pai | Pivô (em pixels, a partir dos pés) | No modelo YSM |
  |---|---|---|---|
  | `root` | (nenhum) | 0, 0, 0 | `Root` |
  | `body` | `root` | 0, 12, 0 (a cintura) | `UpperBody` |
  | `head` | `body` | 0, 24, 0 | `Head` |
  | `right_arm` | `body` | -5, 22, 0 | `RightArm` |
  | `left_arm` | `body` | 5, 22, 0 | `LeftArm` |
  | `right_leg` | `root` | -1.9, 12, 0 | `RightLeg` |
  | `left_leg` | `root` | 1.9, 12, 0 | `LeftLeg` |

  O `body` leva a cabeça e os braços e dobra na cintura (como no YSM); as pernas ficam no `root`, não no `body`.
  `root` move o boneco inteiro (pular, girar, deitar).

  **Ossos de detalhe (opcionais, só nos modelos YSM):** `right_forearm` / `left_forearm` (cotovelo, pivô ±6, 18, 0),
  `right_hand` / `left_hand` (pulso, ±6, 12, 0), `right_lower_leg` / `left_lower_leg` (joelho, ±1.9, 6, 0),
  `right_foot` / `left_foot` (tornozelo, ±1.9, 2, 0). Viram `RightForeArm`, `RightHand`, `RightLowerLeg`,
  `RightFoot`... no modelo. No jogador vanilla não existem: lá o braço ou a perna inteira faz o movimento, então o
  emote tem que ficar bom só com os sete ossos de cima. No modelo-base eles aparecem só como pivôs (sem cubo).
  Outro osso com o nome exato de um osso do modelo (`Hair`, `Tail`, um dedo) também é aceito: mexe só nos modelos que
  o têm.
* **Canais:** rotação em todos os ossos; posição só no `root`. Escala ainda não é lida. Sem morph e sem troca de textura.
* **Taxa:** chaves em **20 por segundo** (o tique do Minecraft). O mod interpola entre elas a cada quadro, então
  60 fps no jogo ficam suaves. Curvas: linear ou "catmullrom" (as duas o mod entende); "bezier" ainda não.
* **Exportação:** *File > Export > Export Bedrock Animations* → um arquivo `.animation.json` por emote, com a animação
  chamada `animation.remoticons.<id>` (por exemplo `animation.remoticons.dance`). O arquivo vai para a pasta
  `remoticons/emotes_server/` do servidor (subpastas à vontade), não para dentro do mod: ver [`MOTOR.md`](MOTOR.md),
  que também explica os emotes de dois ou mais jogadores (`@papel`).
* **Laço:** marque "Loop" nos emotes que ficam até o jogador se mexer (dançar, sentar, deitar, pensar); deixe sem laço
  os de uma vez só (acenar, aplaudir, sim, não, comemorar, rir, pular, girar, vitória). Nos de laço, o primeiro e o
  último quadro precisam ser iguais.
* **Entrada e saída:** comece e termine na pose em pé normal (tudo em zero). O mod mistura 0,15 s na entrada e na saída
  para não "pular".
* **Câmera:** em primeira pessoa o jogador não vê o corpo; a animação vale para os outros jogadores e para a terceira
  pessoa. Não anime a câmera.

### A lista de emotes e o que eu pretendo fazer em cada um

| id | Nome | Duração | Laço | Ideia |
|---|---|---|---|---|
| `wave` | Acenar | 1,5 s | não | braço direito sobe e acena 3 vezes |
| `dance` | Dançar | 2 s | sim | passinho lado a lado, braços alternando para cima |
| `clap` | Aplaudir | 1,5 s | não | mãos batendo na frente do peito, 4 palmas |
| `yes` | Sim | 1 s | não | cabeça acena para baixo 2 vezes, polegar (braço) para frente |
| `no` | Não | 1 s | não | cabeça balança para os lados 2 vezes |
| `sit` | Sentar | 0,6 s de entrada | sim | pernas para frente, corpo desce 10 px, parado |
| `lie` | Deitar | 0,8 s de entrada | sim | `root` gira 90° para trás, deitado no chão |
| `cheer` | Comemorar | 1,5 s | não | os dois braços para cima, pulinho |
| `laugh` | Rir | 1,5 s | não | corpo sacode, mão na barriga |
| `think` | Pensar | 2 s | sim | mão no queixo, cabeça inclinada |
| `jump` | Pular | 1 s | não | agacha e pula (só o `root`, sem sair do lugar no servidor) |
| `spin` | Girar | 1 s | não | `root` dá uma volta de 360° |
| `victory` | Vitória | 2 s | não | braços para cima em V, segura no alto |

*(A forma de tocar a animação no jogo, e de os outros jogadores verem, é a próxima etapa do código; está "a verificar"
no jogo.)*

---

## Resumo: os 40 arquivos

| # | Arquivo | Tamanho | Tipo |
|---|---|---|---|
| 1 | `wheel/base.png` | 512 x 512 | inteira, centro (256,256), aro no raio 240 |
| 2 | `wheel/slice_hover.png` | 512 x 512 | só a fatia de cima |
| 3 | `wheel/slice_drop.png` | 512 x 512 | só a fatia de cima |
| 4 | `wheel/moon.png` | 64 x 64 | inteira |
| 5 | `wheel/center.png` | 256 x 256 | disco raio 100 |
| 6 | `wheel/center_hover.png` | 256 x 256 | disco raio 100 + brilho |
| 7 | `wheel/center_icon.png` | 128 x 128 | inteira |
| 8 | `wheel/hint.png` | 64 x 24 | 9-slice, canto 8 |
| 9 | `wheel/key.png` | 24 x 24 | 9-slice, canto 6 |
| 10 | `editor/window.png` | 128 x 128 | 9-slice, canto 32 |
| 11 | `editor/title_bar.png` | 128 x 40 | 9-slice, canto 16 |
| 12 | `editor/title_moon.png` | 192 x 40 | inteira |
| 13 | `editor/sparkle.png` | 32 x 32 | inteira |
| 14 | `editor/section.png` | 64 x 64 | 9-slice, canto 16 |
| 15 | `editor/close.png` | 32 x 32 | inteira |
| 16 | `editor/close_hover.png` | 32 x 32 | inteira |
| 17 | `editor/search.png` | 64 x 24 | 9-slice, canto 10 |
| 18 | `editor/search_icon.png` | 32 x 32 | inteira |
| 19 | `editor/tile.png` | 64 x 64 | 9-slice, canto 12 |
| 20 | `editor/tile_hover.png` | 64 x 64 | 9-slice, canto 12 |
| 21 | `editor/tile_selected.png` | 64 x 64 | 9-slice, canto 12 |
| 22 | `editor/button_light.png` | 96 x 32 | 9-slice, canto 12 |
| 23 | `editor/button_light_hover.png` | 96 x 32 | 9-slice, canto 12 |
| 24 | `editor/button_dark.png` | 96 x 32 | 9-slice, canto 12 |
| 25 | `editor/button_dark_hover.png` | 96 x 32 | 9-slice, canto 12 |
| 26 | `editor/mouse.png` | 32 x 32 | inteira |
| 27 | `editor/drop_arrow.png` | 32 x 32 | inteira |
| 28 a 40 | `emotes/<id>.png` (13) | 64 x 64 | silhueta branca |

(O 2.14 `scrollbar.png` é opcional e não entra na conta.)

## Como me mandar

O jeito mais fácil: um **.zip** com as pastas `wheel/`, `editor/` e `emotes/` já com os nomes certos, anexado aqui no
projeto. Pode mandar em partes (por exemplo, só a roda primeiro). Se algum desenho precisar de medida diferente da
lista, me diga antes, que eu ajusto o código.
