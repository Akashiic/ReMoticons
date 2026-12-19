# Eclipse • Horizonte
Edição alternativa do ReMoticons. Os 32 sons estão em Ogg Vorbis mono, 44,1 kHz, q8. Mesmos nomes do sounds.json. Em relação ao SFX.md, esta edição substitui intencionalmente os limites de duração, os níveis e a sala curta. Não altere o volume de cada som para compensar a cauda. A roda e os cartões usam níveis menores para evitar acúmulo durante a navegação rápida. Os arquivos ainda podem ser interrompidos pelo limite de vozes e pelas transições no código do mod.

Origem de todos os OGG abaixo: síntese própria em código para o projeto, sem gravações, samples, impulsos comerciais ou licenças externas de áudio. A abertura parte das pistas originais de Bruma, com roteamento novo. Os ambientes são sintetizados. O pacote não inclui áudio de outros jogos.

Para integrar no projeto, copie eclipse/ para src/main/resources/assets/remoticons/sounds/. Para testar, ative apenas o resource pack Horizonte acima de outros pacotes de sons do ReMoticons. Não é necessário instalar os dois ZIPs.

Teste de bancada com 288 sequências de abertura, 1–8 hovers em três velocidades e uso, incluindo a interrupção de hovers, sem outros sons do jogo. Pico estimado mais alto de -3.42 dBTP. Sem validação no cliente. Medições abaixo depois da decodificação (400 ms com passos de 10 ms e pico 4x). Os tempos são a duração do arquivo inteiro, incluindo o decaimento.

| Arquivo | Duração (s) | LUFS-M máx. | dBTP |
|---|---:|---:|---:|
| center_hover.ogg | 0.830 | -29.0 | -14.70 |
| editor_cancel.ogg | 1.180 | -26.0 | -12.23 |
| editor_drop.ogg | 1.320 | -22.5 | -8.43 |
| editor_hover_0.ogg | 0.212 | -40.6 | -23.15 |
| editor_hover_1.ogg | 0.212 | -40.6 | -23.28 |
| editor_hover_2.ogg | 0.212 | -40.6 | -22.56 |
| editor_hover_3.ogg | 0.212 | -40.6 | -22.36 |
| editor_hover_4.ogg | 0.212 | -40.5 | -22.92 |
| editor_invalid.ogg | 0.510 | -26.0 | -9.92 |
| editor_open.ogg | 3.300 | -20.0 | -8.14 |
| editor_pickup.ogg | 0.880 | -29.0 | -16.56 |
| editor_remove.ogg | 1.010 | -29.0 | -16.50 |
| editor_save.ogg | 3.920 | -18.0 | -6.65 |
| emote_use.ogg | 1.810 | -21.5 | -7.39 |
| wheel_close.ogg | 1.680 | -25.0 | -12.33 |
| wheel_hover_0_a.ogg | 0.289 | -37.6 | -22.43 |
| wheel_hover_0_b.ogg | 0.289 | -37.6 | -22.23 |
| wheel_hover_1_a.ogg | 0.289 | -37.5 | -21.36 |
| wheel_hover_1_b.ogg | 0.289 | -37.6 | -21.12 |
| wheel_hover_2_a.ogg | 0.289 | -37.6 | -19.30 |
| wheel_hover_2_b.ogg | 0.289 | -37.6 | -21.80 |
| wheel_hover_3_a.ogg | 0.289 | -37.6 | -21.70 |
| wheel_hover_3_b.ogg | 0.289 | -37.6 | -20.53 |
| wheel_hover_4_a.ogg | 0.289 | -37.6 | -23.55 |
| wheel_hover_4_b.ogg | 0.289 | -37.6 | -23.16 |
| wheel_hover_5_a.ogg | 0.289 | -37.6 | -21.85 |
| wheel_hover_5_b.ogg | 0.289 | -37.6 | -21.95 |
| wheel_hover_6_a.ogg | 0.289 | -37.6 | -20.62 |
| wheel_hover_6_b.ogg | 0.289 | -37.6 | -21.54 |
| wheel_hover_7_a.ogg | 0.289 | -37.6 | -21.24 |
| wheel_hover_7_b.ogg | 0.289 | -37.6 | -21.25 |
| wheel_open.ogg | 3.180 | -19.5 | -8.39 |
