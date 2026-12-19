# O motor de emotes

Como o YSM faz com os modelos: **os emotes ficam só no servidor**. Quem entra recebe a lista, o cliente baixa os
arquivos que ainda não tem (guardados por hash, então só baixa de novo o que mudou) e passa a tocar. O servidor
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
animation.remoticons.carry@wait      (opcional) o que quem começou faz enquanto espera
```

* Todos os papéis são feitos **na mesma cena do Blockbench**, com o mesmo ponto zero: o `root` de cada papel diz onde
  aquele jogador fica em relação a quem começou. O servidor põe cada jogador nesse lugar e virado para esse lado.
* Como funciona no jogo: quem começa escolhe o emote na roda e **fica parado esperando**. Sobre ele aparece um
  **botão "Segure para entrar"** (tecla **G**, muda em Controles), que só aparece para quem **mira nele** de perto
  (até 4,5 blocos). Segurar o G por 1 segundo pede para entrar; o servidor confere (distância, papel livre, espaço no
  lugar), encaixa o jogador e, quando todos os papéis estão ocupados, todos começam juntos.
* Qualquer um sai com **Shift**, e a interação acaba para todos. Também acaba se alguém sair do servidor, morrer,
  mudar de mundo, ou se ninguém entrar em 60 segundos (`waitSeconds`).
* Enquanto está numa interação (ou esperando), o jogador não anda: as teclas de movimento ficam presas. Num emote solo,
  andar, pular ou agachar para o emote.

### Carregar no colo (`"carry": true`)

Um emote de dois papéis vira um **carregar**, como o player carry do Carry On, quando o `.emote.json` diz:

```json
{"name": "Carregar no colo", "carry": true}
```

* O primeiro papel carrega, o segundo é carregado. Quem entra (G) **monta** em quem começou, como num cavalo: o
  servidor faz o `mountEntity`, então a posição, a câmera e a sincronia com os outros jogadores são as do vanilla.
* **Quem carrega anda, pula e corre** com o emote ligado (as teclas não ficam presas, ao contrário das outras
  interações). Quem é carregado **desce com Shift**; quem carrega para o emote com Shift. Nos dois casos o carregado é
  posto no chão **à frente** de quem carregava, virado para ele (ou nos pés dele, se não houver espaço).
* Acaba também se um dos dois morrer, sair, mudar de mundo, ou se o carregado deixar de estar montado.
* Só pode carregar quem está livre (vivo, sem montar nada, sem dormir); quem entra para o emote solo que fazia.
* **No modelo do 3D Futura Engine** (3D Futura Engine com API 9 ou mais nova): quem carrega toca `carryon:player` e quem
  é carregado toca `carryon:princess`, as mesmas animações que o YSM 1.20 toca com o Carry On. Os modelos que trazem
  essas animações usam as suas; os outros usam as do modelo padrão (CC0). O carregado é desenhado no colo pelo
  3D Futura Engine (`CARRY_ON_RIDER`: 0,4 acima e 0,4 à frente dos pés de quem carrega, no giro do corpo dele).
* **No corpo vanilla**: tocam os quadros do próprio arquivo (`@carrier` com os braços para frente, `@carried` deitado
  de lado com o `root`).
* **Câmera de quem é carregado:** os olhos ficam 1,35 bloco acima dos pés de quem carrega e 0,4 à frente, então em
  primeira pessoa ele olha para frente por cima dos braços de quem carrega (sem isso a câmera ficava dentro da cabeça
  dele). Feito no cliente pelo `EntityMountedOffsetMixin` (altura e posição do montado só quando é um carregar).
* **Protocolo 2:** o catálogo leva o `carry`, então cliente e servidor precisam ser atualizados juntos.

## Os dois corpos

* **R15 (modelo YSM, 3D Futura Engine):** os ossos vão direto para o modelo pelo `FuturaModels.setBonePose`, com os
  ossos de detalhe (cotovelo, joelho, mão, pé).
* **R6 (jogador vanilla):** o `ModelBipedEmoteMixin` posa as seis partes depois do vanilla (`BipedSolver`): o `body`
  dobra na cintura levando a cabeça e os braços, como no YSM; antebraço e canela, que o vanilla não tem, giram o braço
  ou a perna inteira pela metade do ângulo deles. A armadura acompanha.
* O `root` (mover, girar, deitar, ser carregado) é feito em volta do desenho do jogador inteiro, então vale igual nos
  dois corpos. A plaqueta do nome fica em pé, sobre o lugar do jogador.
* A entrada e a saída de todo emote são misturadas em 0,15 s.

## Configuração do servidor (`config/remoticons-server.cfg`)

| Chave | Padrão | O que é |
|---|---|---|
| `emotes.folder` | `remoticons/emotes_server` | a pasta, a partir da pasta do servidor |
| `emotes.viewRange` | 96 | até quantos blocos os outros veem o emote |
| `interaction.joinRange` | 4 | distância máxima para entrar numa interação |
| `interaction.waitSeconds` | 60 | quanto tempo quem começou espera |

## Requisitos

* O mod no servidor e nos clientes, com o **UniMixins** nos clientes (o mixin do corpo vanilla). No servidor o mixin
  não é usado.
* Cache do cliente: `.minecraft/remoticons/cache/` (pode ser apagada; baixa de novo).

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
emote, a câmera em primeira pessoa de quem é carregado, o Shift de quem é carregado (desce à frente) e o fim do emote
de quem carregava. O Steve e a Alex do 3D Futura Engine no colo foram vistos no harness dele (sem flutuar).

**A conferir no jogo:**

* dois jogadores de verdade num servidor dedicado (o pedido de entrar, o encaixe, a sincronia, o Shift), e o
  carregar no TEOF (outros mods que mexem em montaria, como o próprio Carry On se houver);
* o colo com modelos do 3D Futura Engine de tamanhos diferentes, e o Steve e a Alex carregados em jogo;
* cliente sem o mod num servidor com ele, e o contrário (deveria entrar nos dois casos);
* emotes grandes e muitos jogadores baixando ao mesmo tempo.
