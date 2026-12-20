# O motor de emotes

Como o YSM faz com os modelos: **os emotes ficam só no servidor**. Quem entra recebe a lista, o cliente baixa os
arquivos, **criptografados**, guarda **só na memória** enquanto está conectado e passa a tocar. O servidor
confere cada uso e avisa os jogadores por perto, que veem o emote também. Quem entra sem o mod continua entrando
(só não vê os emotes); um cliente com o mod num servidor sem ele também entra (a roda fica vazia e avisa).

**O mod não traz nenhum emote.** O servidor só cria a pasta `emotes_server/` vazia, o cliente só guarda o que o
servidor mandou, e a roda de um jogador novo começa vazia: ele põe os emotes do servidor nela em "Editar roda". Os
ícones e nomes que o mod tem (`EmoteRegistry.BUILT_IN`) só são usados quando um emote do servidor tem um desses ids.

O código: `engine/` (puro, testado em `EngineTest` e `SessionsTest`), `server/` (`ServerEngine`, `ServerConfig`,
`EmoteCommand`), `client/engine/` e o mixin `mixin/mixins/client/ModelBipedEmoteMixin`.

## Onde ficam os emotes

Na pasta do servidor (onde o `server.jar` roda, ao lado de `server.properties`):

```
<pasta do servidor>/remoticons/emotes_server/
├─ solo/
│  ├─ acenar.animation.json
│  ├─ sentar.animation.json
│  ├─ sentar.emote.json      (opcional: o nome na roda)
│  └─ sentar.png             (opcional: o ícone)
└─ duplas/
   ├─ colo.animation.json
   └─ colo.emote.json
```

* A pasta é **criada sozinha** na primeira vez que o servidor sobe.
* **Subpastas são lidas** (até 16 níveis), então dá para organizar como quiser: `solo/`, `duplas/`, `danças/`... A
  pasta não muda o nome do emote; só serve para organizar. Arquivos e pastas que começam com `.` são pulados.
* O caminho pode ser mudado em `config/remoticons-server.cfg` (`folder`).
* Depois de mexer na pasta: `/remoticons reload` (ou `/emotes reload`, só op) lê tudo de novo e manda a lista nova a
  quem está online. `/remoticons list` mostra o que foi lido. Arquivos com problema vão para o log do servidor e não
  derrubam nada: o emote com erro fica de fora, os outros entram.
* Limites: 512 KB por arquivo, 32 MB no total, 1024 emotes, ícone de até 64 KB.

Os emotes não ficam neste repositório nem no jar do cliente: só na pasta do servidor. Os exemplos de teste (aceno,
sentar no chão e carregar no colo) são guardados fora do GitHub.

## O arquivo do emote

É o `.animation.json` do Blockbench ("Bedrock Entity", *File > Export > Export Bedrock Animations*), no esqueleto do
modelo-base [`docs/emote-rig/`](emote-rig/) (ossos e pivôs na parte 5 do [`ASSETS.md`](ASSETS.md) e em
[`ANATOMIA.md`](ANATOMIA.md)). Só keyframes, como no Roblox: rotação em qualquer osso, posição só no `root`.

* **O nome da animação dá o id do emote:** é o que vem depois do último ponto. `animation.remoticons.dance` é o emote
  `dance`. Um arquivo pode ter várias animações (vários emotes).
* **Laço:** "Loop" marcado = toca até o jogador se mexer; sem laço = uma vez só; "Hold on last frame" = para na última
  pose e fica (sentar, deitar) até o jogador se mexer.
* **Nome na roda:** um `.emote.json` com `{"name": "Sentar no chão"}`, com o mesmo nome do arquivo da animação e ao
  lado dele (`sentar.animation.json` + `sentar.emote.json`), ou com o id do emote em qualquer lugar da pasta
  (`sit.emote.json`). O do id vale primeiro; o do lado só vale quando o arquivo tem um emote só. Sem nenhum, a roda usa
  a tradução do mod (para os ids que o mod conhece) ou o próprio id.
* **Ícone:** um `.png` pelas mesmas regras (`sentar.png` ao lado, ou `sit.png`), branco em fundo transparente (a roda
  pinta na cor dela), como os da parte 3 do `ASSETS.md`. Sem ícone, a roda usa o do mod para os ids que ele conhece,
  ou a inicial do nome.
* Expressões Molang (texto no lugar de número) ainda não são lidas: viram 0, com aviso no log.

### Emotes de interação (2 a 4 jogadores)

Uma animação por papel, com `@papel` no fim do nome, no mesmo arquivo:

```
animation.remoticons.carry@carrier   quem começa (o primeiro do arquivo)
animation.remoticons.carry@carried   quem entra
animation.remoticons.carry@wait      (opcional) pose de quem começou enquanto espera andando (sem ela: nenhuma)
```

* Todos os papéis são feitos **na mesma cena do Blockbench**, com o mesmo ponto zero: o `root` de cada papel diz onde
  aquele jogador fica em relação a quem começou. O servidor põe cada jogador nesse lugar e virado para esse lado.
* Como funciona no jogo: quem começa escolhe o emote na roda e **fica parado esperando**. Sobre ele aparece um
  **botão "Segure para entrar"** (tecla **G**, muda em Controles), que só aparece para quem **mira nele** de perto
  (até 4,5 blocos). Segurar o F por 1 segundo (tecla em Controles, "Segurar (emote em dupla)") pede para entrar; o servidor confere (distância, papel livre, espaço no
  lugar), encaixa o jogador e, quando todos os papéis estão ocupados, todos começam juntos.
* Qualquer um sai com **Shift+Z** (agachar e a tecla da roda juntos), e a interação acaba para todos. Shift sozinho não
  encerra nada, e Z com Shift apertado não abre a roda. Também acaba se alguém sair do servidor, morrer,
  mudar de mundo, ou se ninguém entrar em 60 segundos (`waitSeconds`).
* Enquanto está numa interação (ou esperando), o jogador não anda: as teclas de movimento ficam presas. Num emote solo,
  andar, pular ou agachar para o emote (e Shift+Z também).

### Carregar no colo (`"carry": true`)

Um emote de dois papéis vira um **carregar**, como o player carry do Carry On, quando o `.emote.json` diz:

```json
{"name": "Carregar no colo", "carry": true}
```

* O primeiro papel carrega, o segundo é carregado. Quem entra (G) **monta** em quem começou, como num cavalo: o
  servidor faz o `mountEntity`, então a posição, a câmera e a sincronia com os outros jogadores são as do vanilla.
* **Esperando, quem começou anda livre e sem pose** (2026-12-20, pedido do Gabriel): o colo é ligado na roda, o
  jogador continua andando, pulando e correndo normalmente, com o botão "Segure para entrar" sobre ele. **Quem
  decide a pose da espera é o arquivo**: sem `carry@wait` nenhuma pose é desenhada; com `carry@wait`, ela é tocada só
  nos ossos (braços, cabeça) enquanto ele anda, sem prender o corpo no lugar. A pose de carregar só começa quando
  alguém entra (G) ou é pego com um clique.
  A espera acaba nos mesmos 60 s, com Shift+Z, ou se ele montar em algo, dormir ou mudar de mundo. **A conferir no
  jogo.**
* **Quem carrega anda, pula e corre** com o emote ligado (as teclas não ficam presas, ao contrário das outras
  interações). Quem é carregado **desce com Shift+Z**; quem carrega para o emote com Shift+Z. Shift sozinho não faz o carregado
  descer (o cliente segura o agachar dele, porque o vanilla desmonta quem agacha montado) e, em quem carrega, só agacha. Nos dois casos o carregado é
  posto no chão **à frente** de quem carregava, virado para ele (ou nos pés dele, se não houver espaço).
* Acaba também se um dos dois morrer ou sair do servidor.
* **Teleportes** (2026-12-20): se quem carrega se teleporta (Essentials `/tpa`, `/home`, `/spawn`, `/warp`, `/tp`, um
  mod, outro mundo ou dimensão), quem está no colo **vai junto**: o servidor o leva até quem carrega e o monta de novo
  no tique seguinte. Quem está **no colo não consegue se teleportar**: o teleporte é cancelado e ele vê "Você está no
  colo de alguém: Shift+Z para descer antes de se teleportar". Se um mod o tirar de lá mesmo assim, ele é trazido de
  volta ao colo. Se outro plugin recusar levar o carregado (uma região protegida, por exemplo), ou se em 3 tentativas
  ele não chegar, o colo acaba. Num servidor Crucible isso passa pelos eventos `PlayerTeleportEvent` e
  `PlayerPortalEvent` do Bukkit (`server/BukkitTeleports`, por reflexão: o mod continua sem depender do Bukkit); sem
  Bukkit, o mod leva o carregado sozinho e não tem como cancelar o teleporte dele, só trazê-lo de volta. Troca de
  servidor pelo Velocity não entra: quem carrega sai do servidor e o colo acaba. Os ouvintes foram conferidos contra o
  `SimplePluginManager` de verdade da API do Bukkit (cancelar, não cancelar o teleporte do próprio mod, voltar depois de
  um `/reload`); **no jogo, a conferir**.
* Só pode carregar quem está livre (vivo, sem montar nada, sem dormir); quem entra para o emote solo que fazia.
* **Pegar com um clique** (protocolo 5): enquanto espera no emote de carregar, quem começou pode clicar (botão
  esquerdo ou direito) em outro jogador perto, e ele vai para o colo sem segurar F. O clique não bate nem usa o item da
  mão. Valem as mesmas regras de quem entra (perto, livre, sem uma interação dele; um emote solo dele acaba), e quem foi
  pego vê "Fulano pegou você no colo (Shift+Z para descer)" e desce com **Shift+Z**, como sempre. Quem pode fazer isso é
  `grab` em `config/remoticons-server.cfg`, seção `interaction`: `permission` (o padrão: operadores e quem tiver a
  permissão `remoticons.carregar.forcar`, pelo LuckPerms por exemplo), `everyone` ou `nobody`. Cada vez que alguém é
  pego fica uma linha no log do servidor. **A conferir no jogo** (testado só nos testes de unidade).
* **No modelo do 3D Futura Engine** (3D Futura Engine com API 9 ou mais nova): quem carrega toca `carryon:player` e quem
  é carregado toca `carryon:princess`, as mesmas animações que o YSM 1.20 toca com o Carry On. Os modelos que trazem
  essas animações usam as suas; os outros usam as do modelo padrão (CC0). O carregado é desenhado no colo pelo
  3D Futura Engine (`CARRY_ON_RIDER`: 0,4 acima e 0,4 à frente dos pés de quem carrega, no giro do corpo dele).
* **No corpo vanilla**: tocam os quadros do próprio arquivo (`@carrier` com os braços para frente, `@carried` deitado
  de lado com o `root`).
* **Câmera de quem é carregado:** a câmera fica na cabeça dele, onde ela é desenhada (2026-12-20, pedido do
  Gabriel). Deitado de lado nos braços, a cabeça vai para um lado de quem carrega: no colo de exemplo, uns 0,7 bloco
  para o lado e 1,2 de altura. A conta usa o `root` e o osso `body` do papel carregado, os mesmos que desenham o
  corpo (`Carry.riderEyes`, `body/EyeShift`). Com o 3D Futura Engine usa a pose do `carryon:princess` do modelo
  padrão no lugar do `CARRY_ON_RIDER`; um modelo com o seu próprio princess pode deitar o jogador um pouco diferente.
  Antes a câmera ficava num ponto fixo (1,35 de altura, 0,4 à frente), na frente do rosto de quem carrega. Feito no
  cliente pelo `EntityMountedOffsetMixin` (altura e posição do montado só quando é um carregar). Visto no cliente de
  teste (corpo vanilla); **com modelo 3D e no TEOF, a conferir**.
  Para comparar: no Carry On (código atual do autor) quem é carregado fica 0,4 acima e 0,6 à frente dos pés de quem carrega, e a
  câmera fica na altura normal dos olhos a partir daí (uns 2 blocos), sem seguir a cabeça; o YSM só toca o
  `carryon:princess` e não mexe na câmera. O Carry On também prende o olhar do carregado a 30° do de quem carrega.
* **Protocolo:** o catálogo leva o `carry` (desde o protocolo 2), então cliente e servidor precisam ser atualizados
  juntos.

### Puxar com um clique (`"forcar": true`)

Qualquer emote de **dois papéis ou mais** (que não seja de carregar) pode deixar quem começou **puxar** outro jogador
para dentro, sem ele segurar F, como no colo, quando o `.emote.json` diz (2026-12-20, pedido do Gabriel):

```json
{"name": "Estudo de contato", "forcar": true}
```

* Enquanto espera, quem começou clica (botão esquerdo ou direito) em outro jogador perto: ele vai para o **próximo
  papel livre**, no lugar e virado para o lado que o `root` daquele papel diz, igual a quem entra com F. Quando todos
  os papéis estão ocupados, todos começam juntos. O clique não bate nem usa o item da mão.
* Valem as mesmas regras de quem entra (perto, livre, sem uma interação dele, espaço no lugar; um emote solo dele
  acaba). Quem foi puxado vê "Fulano puxou você para um emote (Shift+Z para sair)" e sai com **Shift+Z**, o que acaba
  a interação para todos, como sempre. Quem clicou vê o motivo quando não dá ("Chegue mais perto para puxar"...).
* Quem pode puxar é a **mesma regra do colo**: `grab` em `config/remoticons-server.cfg` (`permission` = operadores e
  a permissão `remoticons.carregar.forcar`; `everyone`; `nobody`). Cada vez fica uma linha no log do servidor.
* Também vale `"force": true`. Num emote solo o `forcar` é ignorado (com aviso no log). Com `"carry": true` o emote já
  pode ser pego com um clique; o `forcar` não muda nada nele.
* **Protocolo 6**: o catálogo leva o `forcar`, então cliente e servidor precisam ser atualizados juntos.
* Testado nos testes de unidade; **no jogo, com dois jogadores, a conferir**.

## A câmera segue o corpo

Quando o emote abaixa ou move o jogador (sentar, ajoelhar, deitar, se curvar), a câmera vai junto, em primeira e em
terceira pessoa: os olhos ficam onde o emote põe a cabeça (`body/EyeShift`, `client/engine/EmoteCamera`, mixin
`EntityRendererCameraMixin` no fim do `orientCamera`). Conta o `root` (posição e giro) e o osso `body`, que dobra na
cintura e leva a cabeça (anatomia do YSM); o giro da própria cabeça não, para a câmera continuar olhando para onde o
jogador olha. Entra e sai com a mesma transição do emote. Vale para o corpo vanilla e para o modelo 3D (a conta é a
do esqueleto do emote, a mesma para os dois). O colo fica de fora: quem é carregado já tem a câmera no colo.

Visto no cliente de desenvolvimento (2026-12-20, emote "sentar" com `root` y -11): de pé a mira fica no bloco à altura
dos olhos (1,62); sentado ela desce para perto de 0,93, e em terceira pessoa a câmera gira em volta da cabeça abaixada.
**No TEOF, a conferir** (outros mods que mexem na câmera).

## Os dois corpos

* **R15 (modelo YSM, 3D Futura Engine):** os ossos vão direto para o modelo pelo `FuturaModels.setBonePose`, com os
  ossos de detalhe (cotovelo, joelho, mão, pé).
* **R6 (jogador vanilla):** o `ModelBipedEmoteMixin` posa as seis partes depois do vanilla (`BipedSolver`): o `body`
  dobra na cintura levando a cabeça e os braços, como no YSM; antebraço e canela, que o vanilla não tem, giram o braço
  ou a perna inteira pela metade do ângulo deles. A armadura acompanha.
* O `root` (mover, girar, deitar, ser carregado) é feito em volta do desenho do jogador inteiro, então vale igual nos
  dois corpos. A plaqueta do nome fica em pé, sobre o lugar do jogador.
* A entrada e a saída de todo emote são misturadas em 0,15 s.

## Proteção dos emotes (protocolo 3; o 4 só acrescentou o desbloqueio)

* **No caminho:** a cada conexão, cliente e servidor combinam uma chave só daquela conexão (Diffie-Hellman, grupo de
  2048 bits do RFC 3526; um par novo dos dois lados a cada vez). Cada pedaço de arquivo (até 30 000 bytes) vai
  selado com AES-128-GCM, preso ao arquivo e ao lugar dele: quem grava o tráfego não vê emote nenhum, e um pedaço
  trocado, mudado ou de outra conexão é jogado fora. Tudo com o que o Java já traz (Java 8 do cliente e 21 do
  servidor), sem biblioteca nativa. Código: `engine/Seal` (a chave e o selo) e `engine/Download` (os pedaços
  juntados na memória), testados em `SealTest` e `DownloadTest`.
* **No cliente:** os arquivos ficam só na memória, enquanto ele está conectado (ao sair, somem). Nada é escrito em
  disco, nem os ícones (lidos da memória). O jar do mod não traz emote nenhum, e a roda de um jogador novo começa
  vazia.
* **Limites contra abuso:** o servidor manda cada arquivo uma vez por catálogo, no máximo o dobro da biblioteca por
  conexão, responde a um hello repetido no máximo a cada 5 s e faz no máximo 5 trocas de chave por login. O cliente
  guarda no máximo 48 MB e 1024 emotes, e pede os arquivos em pacotes de até 500.
* **O que isso não impede:** o próprio cliente precisa abrir os arquivos para tocar, então alguém que modifique o
  cliente (um mod que leia a memória, um depurador, uma versão alterada do ReMoticons onde a lista de mods permitidos
  não é conferida) consegue copiar os emotes, como acontece com os modelos do YSM. A proteção tira os emotes do
  disco e do tráfego; não substitui o CastleOfStone. Em single player a pasta de emotes está no próprio computador.

## Atrás de um proxy (Velocity, BungeeCord)

O servidor de produção fica atrás de um proxy Velocity, com o servidor de jogo fechado (só o proxy entra nele).

* **O canal passa pelo proxy:** o `remoticons` é um canal do FML, e o cliente o anuncia no `REGISTER` do aperto de
  mão do FML. O Velocity repassa as mensagens de canais anunciados nos dois sentidos, como já faz com o do
  3D Futura Engine. Nada a configurar no proxy.
* **A criptografia é de ponta a ponta:** a chave é combinada entre o cliente e o servidor de jogo, então nem o proxy
  nem a rede entre o proxy e o servidor (sem a criptografia do Minecraft quando o servidor está em modo offline)
  veem os emotes.
* **Troca de servidor pelo proxy:** a conexão com o proxy continua aberta, então o cliente não recebe "desconectou".
  Ele percebe a troca pelo "join game" novo (o Minecraft cria um controlador de jogador novo; morrer ou mudar de mundo
  não cria) e começa tudo de novo: chave nova, hello, o catálogo do servidor novo. Um servidor sem o ReMoticons deixa
  a roda vazia. O servidor antigo esquece o jogador ao vê-lo sair.
* Os pacotes respeitam o limite do 1.7.10 (32 767 bytes): pedaços de até 30 000 bytes, pedidos de até 500 arquivos.

## Desbloqueio: quem pode usar cada emote (protocolo 4)

Todo emote do servidor começa **bloqueado**. O jogador vê todos na aba **Emotes** do menu "Organizar emotes" (com
cadeado e uma prévia: o próprio boneco dele fazendo o emote, só na tela dele), mas só usa os que tem. Os que ele tem
ficam na aba **Meus Emotes**, a primeira, e só eles vão para a roda.

* **Quem tem todos:** operadores (`/op`), o dono de um mundo de single player, quem recebeu `*`, e no Crucible quem
  tem a permissão `remoticons.todos` (do LuckPerms, por exemplo para um cargo).
* **Um a um:** `/remoticons dar <jogador> <emote>` ou a permissão `remoticons.emote.<id>`.
* O servidor confere a cada uso: um cliente alterado que peça um emote bloqueado recebe "está bloqueado" e nada toca.
  Um emote que o jogador perdeu continua na roda dele, apagado e com cadeado.
* Quem **entra** num emote de dupla (segurando o botão) não precisa tê-lo, a não ser com `joinNeedsUnlock=true`.
* O servidor diz ao cliente o que ele tem (mensagem `Owned`) depois do catálogo e sempre que muda; confere de novo a
  cada 5 s (um `/op`, um cargo novo no LuckPerms ou o arquivo editado à mão aparecem sozinhos).

### Comandos (operador ou console)

| Comando | O que faz |
|---|---|
| `/remoticons dar <jogador> <emote> [emote...]` | desbloqueia (vários separados por espaço ou vírgula) |
| `/remoticons dar <jogador> *` ou `/remoticons liberartudo <jogador>` | todos, inclusive os que forem adicionados depois (bom para streamer) |
| `/remoticons tirar <jogador> <emote...>` | bloqueia de novo; `tirar <jogador> *` tira tudo, inclusive o `*` |
| `/remoticons ver <jogador>` | o que ele tem |
| `/remoticons list`, `/remoticons reload` | como antes |

Em inglês também: `give`, `unlockall`, `take`, `show`; e `/emotes` no lugar de `/remoticons`. O jogador pode ser
dado pelo nome, se estiver online ou já tiver entrado neste servidor (o servidor acha o UUID no cache de nomes do
Forge, sem perguntar à Mojang), ou pelo UUID, que funciona sempre, até antes de ele entrar. Uma loja, um plugin de
caixas ou um site desbloqueia um emote rodando `remoticons dar <jogador ou UUID> <emote>` pelo console; prefira o
UUID (`%player_uuid%` ou o equivalente do plugin).

### O arquivo (`remoticons/desbloqueios.txt`)

Um jogador por linha, legível e editável à mão (o servidor relê quando o arquivo muda):

```
069a79f4-44e9-4726-a5be-fca90e38aaf5 Notch: *
61699b2e-d327-4a01-9f1e-0ea8c3f06bc6 jeb_: wave, sit, dance
```

Uma linha que o servidor não entende (UUID errado, emote com espaço) é avisada no log e **mantida como está** quando
o servidor grava o arquivo de novo; se o arquivo não puder ser lido, o servidor guarda o que leu antes e não grava
nada por cima dele até que volte a ser lido. Um BOM (Bloco de Notas do Windows) no começo é aceito.

Vários servidores atrás do mesmo proxy podem apontar `unlocks.file` para o mesmo arquivo (se estiverem na mesma
máquina): cada um relê o arquivo quando o outro o muda. Dois comandos no mesmo instante em servidores diferentes
podem se atropelar; para muitos servidores, um banco de dados fica para depois.

## Configuração do servidor (`config/remoticons-server.cfg`)

| Chave | Padrão | O que é |
|---|---|---|
| `emotes.folder` | `remoticons/emotes_server` | a pasta, a partir da pasta do servidor |
| `emotes.viewRange` | 96 | até quantos blocos os outros veem o emote |
| `interaction.joinRange` | 4 | distância máxima para entrar numa interação |
| `interaction.waitSeconds` | 60 | quanto tempo quem começou espera |
| `unlocks.locked` | true | emotes começam bloqueados; `false` libera todos para todos (o comportamento antigo) |
| `unlocks.file` | `remoticons/desbloqueios.txt` | onde ficam os desbloqueios |
| `unlocks.joinNeedsUnlock` | false | quem entra num emote de dupla também precisa tê-lo |

## Requisitos

* O mod no servidor e nos clientes, com o **UniMixins** nos clientes (o mixin do corpo vanilla). No servidor o mixin
  não é usado.
* Nada de emote fica no disco do jogador (veja "Proteção dos emotes"). A pasta `.minecraft/remoticons/cache/` das
  versões antigas é apagada quando o jogo abre.

## Visto e a conferir

Visto no cliente de desenvolvimento (servidor integrado, sem tela, com capturas): a lista e o download, o aceno, o
sentar (descendo pelo `root`), o botão "Segure para entrar" sobre quem espera, e o colo com dois jogadores (o segundo
era um jogador falso do teste, posto direto no cliente).

Visto também no TEOF 7.1 (2026-12-19): servidor Crucible com os arquivos do servidor de produção (sem os plugins de
rede, login e Discord) e o cliente TEOF completo, um jogador só. A lista lida das subpastas, o download, os nomes dos
`.emote.json`, o aviso "esperando alguém segurar o botão", e o aceno, o sentar e a espera do colo no corpo vanilla, no
modelo padrão do 3D Futura Engine (`builtin:default`), no Steve e na Alex do 3D Futura Engine
(`builtin:misc/2_steve`, `builtin:misc/1_alex`) e num modelo do servidor (`gojosensei`, 90 ossos). E o
`/remoticons reload` com o servidor ligado: o emote trocado foi baixado de novo pelo cliente.

Visto com **dois clientes de desenvolvimento** num mundo aberto em LAN (2026-12-19), o carregar no colo no corpo
vanilla e no modelo padrão do 3D Futura Engine: a espera, o G de quem entra, a montaria, quem carrega andando com o
emote, a câmera em primeira pessoa de quem é carregado, o Shift de quem é carregado (desce à frente; hoje é Shift+Z, ver abaixo) e o fim do emote
de quem carregava. O Steve e a Alex do 3D Futura Engine no colo foram vistos no harness dele (sem flutuar).

Visto com dois clientes de desenvolvimento em LAN (2026-12-19), no protocolo 3: os dois baixaram os arquivos e o
ícone criptografados, cada um viu o emote do outro, nenhum arquivo de emote ficou no disco, e a pasta `cache/` antiga
foi apagada na abertura. A troca de chave entre Java 8 (cliente) e Java 21 (servidor) foi conferida fora do jogo.

A troca de servidor foi simulada no cliente de desenvolvimento (um controlador de jogador novo, como o "join game"
do proxy faz): o cliente refez a chave e baixou o catálogo de novo, e os dois jogadores se viram depois.

**A conferir no jogo:**

* o **Shift+Z** (2026-12-20, trocou o Shift): quem é carregado segurando Shift não desce, Shift+Z desce os dois
  lados, e o Z com Shift não abre a roda (testado só nos testes de unidade e no build);

* atrás do Velocity de verdade: entrar, trocar de servidor e voltar;
* dois jogadores de verdade num servidor dedicado (o pedido de entrar, o encaixe, a sincronia, o Shift+Z), e o
  carregar no TEOF (outros mods que mexem em montaria, como o próprio Carry On se houver);
* o colo com modelos do 3D Futura Engine de tamanhos diferentes, e o Steve e a Alex carregados em jogo;
* cliente sem o mod num servidor com ele, e o contrário (deveria entrar nos dois casos); cliente do protocolo 2 num
  servidor do 3 (não recebe emotes);
* emotes grandes e muitos jogadores baixando ao mesmo tempo.
