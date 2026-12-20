# ReMoticons: arte em alta definição (substitui os tamanhos do `ASSETS.md`)

Este documento é a especificação da arte nova: a roda, o menu "Organizar emotes" com as duas abas (**Meus Emotes** e
**Emotes**), os cadeados e a prévia. Ele vale **por cima** do `ASSETS.md`: o que está lá sobre estilo, cores e o que
cada peça é continua valendo; **os tamanhos de lá não valem mais**. Onde os dois discordarem, vale este.

A imagem de referência é a "Provador de Emotes com Preview Dançante" (dezembro de 2026). O objetivo é que o jogo fique
igual a ela em nitidez, em qualquer monitor.

---

## 1. Por que a versão atual parece "144p"

Medido no código e nos arquivos do mod (não é impressão):

| Peça | Arquivo hoje | Tamanho na tela (GUI escala 3, 1080p) | Quanto é esticado |
|---|---|---|---|
| Janela (`editor/window.png`) | 128 x 128 | 1380 x 780 px | **10,8 vezes** na largura |
| Quadros (`editor/section.png`) | 64 x 64 | ~700 x 576 px | **11 vezes** |
| Cartão de emote (`editor/tile.png`) | 64 x 64 | 156 x 156 px | 2,4 vezes |
| Botão (`editor/button_*.png`) | 96 x 32 | 240 x 54 px | 2,5 vezes |
| Ícone de emote (`emotes/*.png`) | 64 x 64 | ~80 px (cartão), ~150 px (roda) | até 2,3 vezes |
| Roda (`wheel/base.png`) | 512 x 512 | ~830 px (1080p), ~1660 px (4K) | 1,6 a 3,2 vezes |

Uma imagem esticada mais de 1 vez perde nitidez; 10 vezes vira borrão. A regra antiga ("2x o tamanho da GUI") só era
nítida até a GUI escala 2, e o Minecraft escolhe sozinho a escala **4 em 1080p** e **6 em 1440p** (no modo "Auto").

O texto usava a fonte de pixels do Minecraft. **Isso já foi resolvido no código** (seção 4): o texto agora é desenhado
com uma fonte serifada de verdade, suave, em qualquer tamanho. Você não precisa fazer nada de texto.

---

## 2. A regra de nitidez: 6 pixels por unidade de GUI ("@6x")

"Unidade de GUI" é a medida que o Minecraft usa para as telas: na GUI escala 1 cada unidade é 1 pixel do monitor, na
escala 4 cada unidade é 4 pixels. Todas as medidas da seção 6 são dadas em **unidades de GUI** e em **pixels do
arquivo**, já multiplicadas por 6.

- **Toda peça do menu é feita a 6 pixels por unidade de GUI.** Fica nítida até a GUI escala 6 (o "Auto" de um monitor
  1440p) e em 1080p é desenhada reduzida, que sempre fica nítida.
- **As peças da roda** (pasta `wheel/`) crescem com a altura da tela, não com a escala da GUI: elas são feitas para
  um monitor 4K (seção 6.1).
- O código reconhece sozinho a arte nova pelo tamanho do arquivo: um arquivo com o tamanho antigo é desenhado como
  antes, um arquivo com qualquer outro tamanho é lido como @6x. Por isso **o canto dos 9-slice precisa ter exatamente
  o número de pixels da tabela** (seção 3).
- O jogo gera mipmaps (versões reduzidas) das texturas, então reduzir é sempre seguro. **Ampliar nunca é.**

### Proibido (é o que causa o "144p")

1. **Ampliar uma imagem pequena** para chegar no tamanho pedido (inclusive com IA de "upscale"). Refaça a peça no
   tamanho final, de preferência em vetor (Illustrator, Figma, Affinity, Inkscape) e exporte no tamanho da tabela.
2. **Pixel art ou serrilhado**: bordas sem suavização (antialiasing), redimensionamento por "vizinho mais próximo".
3. **Linhas finas demais**: nenhum traço visível com menos de **6 px** no arquivo (1 unidade de GUI). Um traço de 2 px
   some na GUI escala 2. O fio dourado das bordas da referência tem 2 unidades de GUI: **12 px**.
4. **Texto dentro da imagem** (nem o "X" de fechar como letra: desenhe o X como forma). Todo texto vem do código.
5. **Sombra ou brilho cortado** na borda do arquivo: deixe a margem dentro do arquivo (seção 3).

---

## 3. Regras técnicas de cada arquivo

- **Formato:** PNG, RGBA 8 bits por canal (32 bits), sRGB. Sem perfil de cor embutido, sem chunk de gama (o Minecraft
  ignora e alguns editores mudam a cor ao exportar com eles). No Photoshop: "Exportar como", PNG, sem metadados.
- **Transparência sem auréola:** o jogo filtra e reduz as texturas, e a cor dos pixels transparentes "vaza" na borda.
  Os pixels totalmente transparentes precisam ter **a cor da borda vizinha**, não preto nem branco (no Photoshop: o
  padrão de "Exportar como" já faz; no GIMP, desmarque "Salvar cor dos pixels transparentes" só se ela estiver preta;
  no Krita/Affinity, use "alpha bleed"/"dilatar"). Teste: borda escura em volta de um dourado claro = auréola.
- **Alfa reto (não pré-multiplicado).** É o padrão de todo editor.
- **Tamanho máximo:** 4096 px em qualquer lado. Não precisa ser potência de 2.
- **9-slice** (peças marcadas assim): o jogo corta a imagem em 9 partes. Os 4 cantos são desenhados sem esticar; as 4
  bordas esticam só no comprimento; o meio estica nos dois sentidos. Então:
  - **o canto tem exatamente o número de pixels da tabela**, quadrado, nos dois eixos;
  - **tudo que não pode deformar** (ornamentos, estrelinhas, curvas da moldura) fica **dentro dos cantos**;
  - cada borda é **igual ao longo do comprimento** (um fio, um degradê na espessura), sem desenho que mude no meio;
  - o meio é liso, um degradê suave ou uma textura que não denuncie o esticar (o mármore claro da referência só
    funciona porque a janela e os quadros são entregues **no tamanho cheio**: ver a coluna "arquivo" da tabela).
- **Margem para brilho e sombra:** peças inteiras (não 9-slice) que tenham brilho em volta incluem o brilho dentro do
  arquivo; o tamanho da tabela já conta com isso, então desenhe a peça um pouco menor que o quadro.
- **Ícones de emote** e o cadeado das telas escuras: veja as cores na seção 5.

---

## 4. Texto e fonte (já feito no código)

- O texto (título, abas, nomes dos emotes, botões, "Bloqueado", busca, dicas) vem dos arquivos de idioma (pt_BR e
  en_US) e é desenhado em **Spectral** (licença SIL Open Font License, livre para uso comercial):
  - **Spectral ExtraBold**: título, abas, nomes nos cartões e na roda, nome grande da prévia, botões;
  - **Spectral SemiBold**: busca, dicas, "Bloqueado/Desbloqueado".
- Ela é desenhada a partir de letras de 64 px com mipmaps, então fica lisa em qualquer escala.
- **Quer outra fonte?** Mande o arquivo `.ttf` (estático, não "variable"; com acentos do português; licença que permita
  uso comercial e embutir em software). Ele vai em `assets/remoticons/font/display.ttf` (a dos títulos) e
  `assets/remoticons/font/text.ttf` (a do resto); um pacote de recursos também pode trocar.
- Cores do texto (no código; diga se quiser outras): escuro `#1B2448`, claro `#F8EBC4`, apagado `#7A7F92`, dourado
  `#E9BE58`, "Desbloqueado" `#FFE7A3`.

---

## 5. Paleta (a do código; a arte deve casar com ela)

| Nome | Hex | Onde |
|---|---|---|
| Azul-noite | `#16203F` | fundo das peças escuras (barra de título, aba ativa, botão Salvar, painel da prévia) |
| Azul-noite claro | `#2A3A72` | topo do degradê das peças escuras |
| Dourado | `#E9BE58` | molduras, fios, cadeado |
| Dourado escuro | `#9C7222` | sombra do dourado |
| Dourado claro (brilho) | `#FFE08A` / `#FFE7A3` | luzes, estrelas, seleção |
| Creme | `#F6F0E6` | janela, cartões, aba inativa |
| Creme escuro | `#E2D6C1` | base do degradê do creme |
| Texto | `#1B2448` | texto e ícones sobre creme |

- **Ícones dos emotes:** silhueta **branca pura** (`#FFFFFF`) em fundo transparente; o código pinta de azul-noite no
  cartão e de claro na fatia acesa da roda. Nada de cor, sombra ou contorno no ícone.
- **Cadeado:** colorido (dourado com o buraco da chave escuro), porque aparece igual sobre o creme e sobre o azul.

---

## 6. Lista de arquivos

Todos em `assets/remoticons/textures/gui/`. "GUI" é o tamanho desenhado em unidades de GUI; "Arquivo" é o tamanho que
você entrega; "Canto" é o lado do canto do 9-slice, em pixels do arquivo. Marcados **novo** são peças que não existiam.

### 6.1 A roda (`wheel/`): feita para 4K (cresce com a altura da tela)

A roda ocupa 72% da altura da tela: ~780 px de raio no aro em 4K. As proporções internas são as do `ASSETS.md`
(1.1 a 1.7), só que no dobro ou quádruplo do tamanho:

| Arquivo | Arquivo (px) | Tipo | Medidas internas |
|---|---|---|---|
| `wheel/base.png` | 2048 x 2048 | inteira | centro em (1024, 1024), aro externo no raio **960** |
| `wheel/slice_hover.png` | 2048 x 2048 | inteira | só a fatia de cima, mesma geometria da base |
| `wheel/slice_drop.png` | 2048 x 2048 | inteira | idem |
| `wheel/center.png` | 1024 x 1024 | inteira | disco no raio **400** |
| `wheel/center_hover.png` | 1024 x 1024 | inteira | idem, com brilho |
| `wheel/center_icon.png` | 512 x 512 | inteira | ícone "editar roda" |
| `wheel/moon.png` | 256 x 256 | inteira | a lua do topo |
| `editor/drop_arrow.png` | 128 x 128 | inteira | a seta "solte aqui" |
| `wheel/hint.png` | 384 x 96 | 9-slice | canto **24** (etiquetas de dica, 16 de altura na GUI) |
| `wheel/key.png` | 72 x 72 | 9-slice | canto **18** (a tecla dentro da dica) |

### 6.2 O menu "Organizar emotes" (`editor/`), @6x

Medidas no tamanho padrão da janela (460 x 260 de GUI). Em telas menores a janela encolhe e os 9-slice se ajustam.

| Arquivo | GUI | Arquivo (px) | Tipo | Canto |
|---|---|---|---|---|
| `editor/window.png` | 460 x 260 | **2760 x 1560** | 9-slice | **96** |
| `editor/title_bar.png` | 452 x 22 | 2712 x 132 | 9-slice | **48** |
| `editor/title_moon.png` | 96 x 20 | 576 x 120 | inteira | |
| `editor/sparkle.png` | 8 x 8 | 64 x 64 | inteira | |
| `editor/close.png`, `close_hover.png` | 12 x 12 | 72 x 72 | inteira | |
| `editor/section.png` (quadro "Minha roda" e o da direita) | 233 x 192 | 1398 x 1152 | 9-slice | **48** |
| `editor/preview_panel.png` **novo**: o quadro azul da prévia | 205 x 192 | 1230 x 1152 | 9-slice | **72** |
| `editor/preview_stage.png` **novo**: o anel de luz sob os pés | 80 x 16 | 480 x 96 | inteira, somada à luz (fundo preto ou transparente) | |
| `editor/status_line.png` **novo**: o fio de "— Bloqueado —" | 30 x 3 | 180 x 18 | inteira; desenhe só o da **esquerda**, sumindo para a esquerda; o código espelha | |
| `editor/lock.png` **novo**: cadeado fechado | 10 x 12 | 80 x 96 | inteira | |
| `editor/unlocked.png` **novo**: marca de "Desbloqueado" (cadeado aberto ou estrela) | 10 x 12 | 80 x 96 | inteira | |
| `editor/tab.png` **novo**: aba inativa (creme) | 110 x 17 | 660 x 102 | 9-slice | **36** |
| `editor/tab_active.png` **novo**: aba ativa (azul) | 110 x 17 | 660 x 102 | 9-slice | **36** |
| `editor/tab_hover.png` **novo**: brilho da aba inativa sob o mouse | 110 x 17 | 660 x 102 | 9-slice, por cima | **36** |
| `editor/search.png` | 221 x 16 | 1326 x 96 | 9-slice | **30** |
| `editor/search_icon.png` | 10 x 10 | 60 x 60 | inteira | |
| `editor/tile.png` | 52 x 52 | 312 x 312 | 9-slice | **36** |
| `editor/tile_hover.png` | 52 x 52 | 312 x 312 | 9-slice, por cima | **36** |
| `editor/tile_selected.png` | 52 x 52 | 312 x 312 | 9-slice | **36** |
| `editor/tile_locked.png` **novo**: véu por cima do cartão bloqueado (opcional; sem ele o cartão fica igual ao normal, só com o cadeado) | 52 x 52 | 312 x 312 | 9-slice, por cima | **36** |
| `editor/button_light.png`, `button_light_hover.png` (Cancelar) | 80 x 18 | 480 x 108 | 9-slice | **36** |
| `editor/button_dark.png`, `button_dark_hover.png` (Salvar e "Ver prévia") | 80 x 18 | 480 x 108 | 9-slice | **36** |
| `editor/scroll_track.png` **novo**: trilho da barra de rolagem | 4 x 138 | 24 x 828 | 9-slice | **24** |
| `editor/scroll_thumb.png` **novo**: o "puxador" dourado | 6 x 48 | 36 x 288 | 9-slice | **24** |
| `editor/mouse.png` | 10 x 14 | 60 x 84 | inteira | |

### 6.3 Os ícones dos emotes (`emotes/<id>.png`)

| Arquivo | Arquivo (px) | Tipo |
|---|---|---|
| `emotes/<id>.png` (os 13 do `ASSETS.md`) | 256 x 256 | silhueta branca, inteira, com 16 px de margem |

Os ícones que o **servidor** manda (o `<id>.png` ao lado de cada emote na pasta do servidor) seguem a mesma regra:
256 x 256, branco em transparente.

---

## 7. O que é código e não precisa de arte

- Todo texto e sua fonte (seção 4).
- O movimento: abrir, deslizar da aba ativa, cartões caindo, brilhos, faíscas, o pulsar do anel da prévia.
- O boneco da prévia: é o próprio personagem do jogador (skin ou modelo do 3D Futura Engine) fazendo o emote.
- A versão desenhada de cada peça que faltar: qualquer arquivo pode faltar, o menu continua funcionando.

---

## 8. Como conferir antes de mandar (checklist)

1. Abra cada PNG a **100%** no editor: nenhuma borda serrilhada, nenhum borrão, nenhum traço com menos de 6 px.
2. O tamanho do arquivo é **exatamente** o da tabela, e o canto dos 9-slice tem **exatamente** os pixels da tabela.
3. Nenhuma peça foi ampliada de uma menor.
4. Coloque sobre fundo preto e sobre fundo branco: nenhuma auréola em volta do dourado.
5. Teste no jogo com um pacote de recursos: pasta `resourcepacks/ReMoticonsHD/assets/remoticons/textures/gui/...`
   com um `pack.mcmeta`, ative, e use **F3 + T** para recarregar depois de cada troca. Confira nas escalas de GUI
   2, 3, 4 e Auto, em 1080p e (se puder) 1440p.

## 9. Como me mandar

Um ZIP com a pasta `textures/gui/` igual à da seção 6 (pode ser por partes; o que faltar continua desenhado pelo
código). Se você mudar uma medida (um canto maior, por exemplo), me diga a medida: o código usa o canto da tabela.
