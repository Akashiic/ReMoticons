# Sons da interface

Os sons tocados pelo mod são a edição **Horizonte** (do Gabriel, 2026-12-19): origem, medições e fonte em
[`horizonte/`](horizonte/ORIGEM-E-MEDICOES.md). Eles substituem os arquivos de mesmo nome da primeira versão
**Eclipse**, que continua aqui como referência em `eclipse/`. Comportamento no jogo com as caudas longas da Horizonte:
**a verificar**.

A primeira versão (Eclipse), composta e sintetizada do zero em `eclipse/`:

* relatório (processo, técnicas, medições, limitações): [`eclipse/README.md`](eclipse/README.md);
* licenças: [`eclipse/LICENSES.md`](eclipse/LICENSES.md);
* gerador: `cd eclipse && python3 build.py /tmp/eclipse_out`. **Cuidado:** ele grava por cima dos .ogg do mod, que hoje
  são os da Horizonte.

Os .ogg ficam em `src/main/resources/assets/remoticons/sounds/eclipse/`, ligados em `assets/remoticons/sounds.json`
(eventos `remoticons:eclipse.*`) e tocados por `client/Sfx`.

| Evento | Nome | Quando toca |
|---|---|---|
| `eclipse.wheel_open` | Awakening of the Eclipse | a roda abre |
| `eclipse.wheel_hover.<fatia>.<a\|b>` | Starlight | o cursor entra numa fatia com emote (16 toques) |
| `eclipse.center_hover` | Solar Whisper | o cursor chega ao botão do meio |
| `eclipse.emote_use` | Wish Granted | um emote é usado |
| `eclipse.wheel_close` | Fading Moon | a roda fecha sem emote |
| `eclipse.editor_open` | Celestial Archive | o editor abre |
| `eclipse.editor_hover.<n>` | Tiny Constellation | o mouse entra num cartão ou botão (5 toques) |
| `eclipse.editor_pickup` | Floating Star | pegar um emote |
| `eclipse.editor_drop` | Constellation Bound | um emote encaixa numa fatia |
| `eclipse.editor_remove` | Stardust Return | um emote sai da roda |
| `eclipse.editor_invalid` | Sealed Magic | uma ação que não vale |
| `eclipse.editor_save` | Blessing of the Journey | Salvar |
| `eclipse.editor_cancel` | Returning Tide | Cancelar, X ou Esc |

Volume: `config/remoticons.cfg`, `sound.volume` (0 a 1) e `sound.enabled`; no jogo, Volume geral e Jogadores.

## Licença da Horizonte

Confirmado pelo Gabriel em 2026-12-19: todos os sons da Horizonte, incluindo as pistas "Bruma" de onde parte a
abertura, são síntese própria dele, sem samples nem áudio de terceiros. Podem ser distribuídos com o modpack e o
servidor comerciais.
