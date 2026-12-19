# ReMoticons e a anatomia do Yes Steve Model (3D Futura Engine)

No servidor, os jogadores são desenhados pelo **3D Futura Engine** (`futura3d`, o port do Yes Steve Model para a
1.7.10, [Akashiic/YesSteveModel](https://github.com/Akashiic/YesSteveModel), branch `main`). O modelo desses jogadores
não tem as seis partes do jogador vanilla: tem a anatomia do YSM, com muito mais ossos. Este documento diz como um
emote do ReMoticons (formato da parte 5 do [`ASSETS.md`](ASSETS.md)) vira movimento nesse modelo.

O código está em `com.akashic.remoticons.body` (puro, testado em `AnatomyTest` e `BipedSolverTest`) e
`client/FuturaBridge`. Quem toca os emotes (lê o `.animation.json`, o tempo, a rede) é o motor, em
[`MOTOR.md`](MOTOR.md); o que está aqui é o mapeamento que ele usa.

## A anatomia do YSM

Lida do modelo `default` embutido no futura3d (`builtin/default/models/main.json`), que é a referência dos modelos
feitos para o YSM (a armadura, os locators e o braço em primeira pessoa procuram estes nomes):

```
Root
├─ AllBody (cintura)
│  ├─ UpBody
│  │  └─ UpperBody (o tronco; pivô na cintura)
│  │     ├─ AllHead > MHead > Head (> Hair, Face, Eyes...)
│  │     ├─ Arm
│  │     │  ├─ RightArm > RightForeArm > RightHand (> RightHandLocator, BladeLocator)
│  │     │  └─ LeftArm  > LeftForeArm  > LeftHand  (> LeftHandLocator, SheathLocator)
│  │     └─ Breast, Collar, ElytraLocator, BackpackLocator...
│  └─ DownBody
│     ├─ Leg
│     │  ├─ RightLeg > RightLowerLeg > RightFoot
│     │  └─ LeftLeg  > LeftLowerLeg  > LeftFoot
│     └─ Skirt...
└─ molang
```

Diferenças que importam para um emote:

* **Mais articulações:** cotovelo (`ForeArm`), pulso (`Hand`), joelho (`LowerLeg`) e tornozelo (`Foot`).
* **O tronco leva a cabeça e os braços e dobra na cintura.** No vanilla o `bipedBody` gira no pescoço e não leva
  nada. Por isso o esqueleto do ReMoticons passou a ser o do YSM: `body` com pivô na cintura (0, 12, 0), pai de
  `head` e dos braços; pernas no `root`.
* **Pose de descanso diferente:** no `default` os braços já ficam abertos 18° para fora. A rotação do emote é somada
  ao descanso do osso (como no Blockbench), então um "braço para cima" fica uns graus mais aberto num modelo assim.
* **Tamanho:** os modelos são mais altos (a cabeça do `default` está a 33 px do chão, contra 24 no vanilla). Rotação
  não depende de tamanho; deslocamento depende (ver "O que ainda não dá").

## O mapeamento

| ReMoticons | YSM (futura3d) | Vanilla 1.7.10 |
|---|---|---|
| `root` | `Root` | o jogador inteiro |
| `body` | `UpperBody` | `bipedBody` |
| `head` | `Head` | `bipedHead` |
| `right_arm` / `left_arm` | `RightArm` / `LeftArm` | `bipedRightArm` / `bipedLeftArm` |
| `right_leg` / `left_leg` | `RightLeg` / `LeftLeg` | `bipedRightLeg` / `bipedLeftLeg` |
| `right_forearm` / `left_forearm` | `RightForeArm` / `LeftForeArm` | (não tem) |
| `right_hand` / `left_hand` | `RightHand` / `LeftHand` | (não tem) |
| `right_lower_leg` / `left_lower_leg` | `RightLowerLeg` / `LeftLowerLeg` | (não tem) |
| `right_foot` / `left_foot` | `RightFoot` / `LeftFoot` | (não tem) |
| qualquer outro nome (`Hair`, `Tail`, um dedo) | o osso com esse nome, se o modelo tiver | (ignorado) |

* O emote mexe em `UpperBody` e `Head`, não nos pais (`AllBody`, `MHead`...): o respirar e o olhar que o próprio modelo
  anima nesses pais continuam por baixo.
* Os nomes são lidos de qualquer jeito que o arquivo escrever (`BoneNames`): `right_arm`, `rightArm`, `RightArm`,
  `bipedRightArm`. Então um emote feito direto num modelo YSM, com os nomes do YSM, também entra; os ossos de detalhe
  dele só aparecem nos modelos YSM.
* **Graus:** os dois usam a convenção do Blockbench (Bedrock), então os números passam iguais para o futura3d. Para o
  vanilla, `Retarget.toBipedRadians` vira `rotateAngleX/Y/Z` só passando para radianos, sem inverter nada: o
  `ModelBiped` é desenhado com `scale(-1, -1, 1)` e o x espelhado, o que já desfaz a diferença (o `ArmPoses` do
  futura3d faz a mesma conta ao contrário). A versão anterior invertia x e y e o braço subia para o lado errado.

## Como o emote chega ao modelo

`FuturaBridge` acha o futura3d por reflexão (sem dependência: sem ele, nada muda) e usa a API pública
`FuturaModels.setBonePose` (API 6 em diante; o `main` está na 8):

* a cada quadro do emote, antes de o jogador ser desenhado (`RenderPlayerEvent.Pre`), manda os nomes dos ossos e os
  graus (`Retarget.toYsm`, até 48 ossos);
* o `weight` (0 a 1) mistura a animação do próprio modelo com o emote: é a entrada e saída de 0,15 s;
* se as chamadas param, a pose some sozinha em 0,25 s; `FuturaBridge.clear` a tira na hora;
* ossos que o modelo não tem são pulados pelo futura3d;
* `FuturaBridge.isModelled(jogador)` diz se aquele jogador está com modelo (aí o emote vai pelo futura3d) ou é
  desenhado como vanilla (aí vai pelo `ModelBiped`, no motor).

Vale para qualquer jogador que o cliente desenha (o próprio, em terceira pessoa, e os outros), no mundo e nas telas
(inventário).

## O `root` e a hierarquia no vanilla (resolvidos pelo motor)

* **Deslocamento e giro do `root`** (pular, sentar descendo, deitar, ser carregado): o motor não passa pelo
  `setBonePose`, que só gira ossos. Ele põe o desenho do jogador inteiro no lugar (`client/engine/EmoteRender`, entre
  `RenderPlayerEvent.Pre` e `Post`), então vale igual no vanilla e no modelo do futura3d, que desenha dentro desse
  intervalo. No futura3d, a conferir no jogo. A escala do `root` continua de fora.
* **Hierarquia no vanilla:** `BipedSolver` compõe a rotação do `body` na cabeça e nos braços, que giram em volta da
  cintura junto com ele, como no YSM.

## A tecla Z e a roleta do YSM

O futura3d abre a **roleta de emotes dele** também no **Z** (`EmoteKeys.ROULETTE`, como o YSM original). Na 1.7.10
uma tecla só aciona **um** atalho (o `KeyBinding.hash` guarda um por código de tecla), então os dois não podem ficar
no Z. Decisão do Gabriel (2026-12-19): **o Z fica com o ReMoticons**, e a roleta do YSM se abre de dentro da roda.

* No primeiro tique do cliente, se a tecla da roleta do futura3d for a mesma da roda, o ReMoticons a deixa sem tecla
  e salva as opções (`FuturaBridge.takeZFromRoulette`). Faz isso **uma vez só** (marca `rouletteUnboundFromZ` no
  `remoticons.cfg`): quem religar a roleta em Controles fica com a escolha.
* Com a roda aberta, **Tab** fecha a roda sem usar nada e abre a roleta do modelo. A tecla fica no `remoticons.cfg`
  (`futura3d.rouletteKey`, nome de tecla do LWJGL; `NONE` desliga). Não é um atalho de Controles de propósito: no Tab
  ele roubaria a lista de jogadores (o mesmo problema de uma tecla para um atalho só).
* A dica aparece bem discreta no canto de baixo à direita ("Tab Roleta do modelo YSM"), só quando o futura3d está
  instalado e o jogador está com um modelo que tem emotes. Sem o futura3d, nada aparece e a tecla não faz nada.
* A roleta não tem API pública no futura3d: o ReMoticons chega às classes dele pelo nome (`PlayerModels`,
  `LocalEmotes`, `RouletteMenu`, `AnimationRouletteScreen`, `EmoteKeys`). Se uma versão do futura3d mudar esses nomes,
  a dica some e o Tab não faz nada; nada quebra.

## A checar em jogo

* Tudo deste documento (nada foi visto em jogo ainda): o emote num modelo YSM, a mistura de 0,15 s, o tronco
  dobrando na cintura, braços em modelos com descanso aberto, modelos sem algum osso.
* O Z e o Tab no pacote TEOF de verdade: a roleta do futura3d perdendo o Z, o Tab trocando de tela, a dica.
