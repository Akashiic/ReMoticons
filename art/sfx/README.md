# Sons da interface (fontes)

Os sons tocados pelo mod estão em `src/main/resources/assets/remoticons/sounds/` (.ogg Vorbis, mono, 44,1 kHz) e são
ligados em `assets/remoticons/sounds.json` e em `client/Sfx`. Tema: cristal, sinos de vidro, harpa e brilho de lua.

| Evento (`remoticons:`) | Arquivo | Origem | Quando toca | Volume no código |
|---|---|---|---|---|
| `wheel.open` | `wheel/open.ogg` | sintetizado (`synth.py`) | a roda abre | 0.55 |
| `wheel.close` | `wheel/close.ogg` | sintetizado | a roda fecha sem emote (Esc, botão direito, soltar no vazio) | 0.40 |
| `wheel.hover` | `wheel/hover.ogg` | sintetizado | o cursor entra numa fatia; o tom sobe numa escala pentatônica, fatia 0 a 7 (`Sfx.slotPitch`) | 0.32 |
| `wheel.center` | `wheel/center_hover.ogg` | ElevenLabs | o cursor entra no botão do meio | 0.45 |
| `wheel.use` | `wheel/use.ogg` | ElevenLabs | um emote é usado | 0.70, tom ±3% |
| `editor.open` | `editor/open.ogg` | ElevenLabs | o editor abre | 0.60 |
| `editor.close` | `editor/close.ogg` | sintetizado | Cancelar, X ou Esc | 0.50 |
| `editor.hover` | `editor/hover.ogg` | ElevenLabs | o mouse entra num cartão | 0.25, tom ±6% |
| `editor.pick` | `editor/pick.ogg` | sintetizado | pegar um cartão (arrastar ou clicar) | 0.50, tom ±4% |
| `editor.drop` | `editor/drop.ogg` | ElevenLabs | um emote entra numa fatia | 0.60, tom ±3% |
| `editor.remove` | `editor/remove.ogg` | sintetizado | um emote sai da roda | 0.55, tom ±4% |
| `editor.save` | `editor/save.ogg` | ElevenLabs | Salvar | 0.70 |

O jogador ajusta o volume de todos em `config/remoticons.cfg`, `sound.volume` (0 a 1), além do volume geral do jogo.

## Como foram feitos

* **ElevenLabs** (modelo `eleven_text_to_sound_v3`, influência do texto 0.5): pedidos em inglês no estilo
  "Anime fantasy game UI: ... crystal chimes ... celestial shimmer ..., no music, no voice".
* **Sintetizados** em Python (`synth.py`, numpy e scipy): sinos de vidro com parciais inarmônicos (1, 2.76, 5.40, 8.93),
  cordas de harpa de vidro (Karplus-Strong), varreduras de ruído filtrado e reverb por convolução, na escala de Mi
  pentatônica. `python3 synth.py` grava os .wav em `out/`.
* Tratamento: corte do silêncio, entrada de 3 ms, `loudnorm` (-16 LUFS, pico -1 a -3 dB), Vorbis q5.

Os sons foram ouvidos tocando no cliente de desenvolvimento (gravados pela saída do OpenAL); o equilíbrio de volume
com o resto do jogo ainda está **a verificar** no TEOF.
