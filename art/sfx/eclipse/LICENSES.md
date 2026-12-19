# Licenças dos sons "Eclipse"

## Resumo

Os 32 arquivos de som do mod (`src/main/resources/assets/remoticons/sounds/eclipse/*.ogg`), os masters
(`art/sfx/eclipse/masters/*.wav`), as direções A/B/C e a prévia são **obra original deste projeto**, gerada inteira por
código escrito aqui (`dsp.py`, `effects.py`, `master.py`, `build.py`). Eles podem ser distribuídos com o mod, num
modpack comercial e num servidor comercial, nas mesmas condições do próprio ReMoticons, sem atribuição a terceiros e
sem pagamento a ninguém.

## O que NÃO foi usado

* Nenhum sample, loop ou efeito de biblioteca (gratuita ou paga).
* Nenhum SoundFont, instrumento virtual ou impulso de reverb de terceiros: a sala é calculada em `dsp.hall_ir`.
* Nenhum som gerado por IA. Os sons da versão anterior que vinham do ElevenLabs (plano gratuito, que pode não permitir
  uso comercial) foram **apagados** do mod e não estão em nenhum arquivo desta versão.
* Nenhuma melodia ou som de outro jogo ou anime. As referências do briefing (Frieren, Grimgar, Mushoku Tensei, SAO,
  Zelda, Genshin) foram só de clima; os motivos são de 2 a 3 notas em Ré maior/lídio, escritos aqui.

## Ferramentas (só usadas para gerar; nada delas vai dentro dos arquivos de som)

| Ferramenta | Licença | Uso |
|---|---|---|
| Python | PSF | linguagem dos geradores |
| NumPy | BSD-3-Clause | cálculo |
| SciPy | BSD-3-Clause | filtros, reamostragem |
| soundfile (libsndfile) | BSD-3-Clause (LGPL-2.1) | ler e gravar WAV |
| Pedalboard (Spotify) | GPL-3.0 | só o compressor, na masterização; a GPL vale para o programa, não para o áudio que ele processa |
| FFmpeg | LGPL-2.1 / GPL | codificar e decodificar |
| libvorbis | BSD-3-Clause | codificador Vorbis; o formato Ogg Vorbis é livre de royalties |

Os scripts `art/sfx/eclipse/*.py` são código do projeto, com a mesma licença do repositório.

## A página de demonstração

`eclipse-sons-demo.html` embute os sons acima e as texturas Eclipse do próprio projeto (arte do Gabriel, em
`src/main/resources/assets/remoticons/textures/gui/`). Não carrega nada da internet.
