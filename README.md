# ReMoticons

Mod de emotes para o Minecraft 1.7.10 (Forge 10.13.4.1614).

## O que já existe

* **Roda de emotes:** segure **Z** (troca em Controles, categoria ReMoticons). A roda aparece com o cursor; aponte para
  um emote e **solte a tecla** para usar (ou clique nele). Clique no **meio** ("Editar roda") para organizar a roda.
* **Organizar emotes:** a roda do jogador à esquerda e os emotes à direita, com busca (sem ligar para acento:
  "nao" acha "Não"). Arraste um emote para um espaço da roda (ou clique no emote e depois no espaço); arraste um espaço
  para outro para trocar; arraste para fora ou clique com o botão direito para tirar. Nada muda até **Salvar**.
* A roda fica salva em `config/remoticons.cfg`, no cliente.
* Escolher um emote dispara `EmotePlayEvent` no `MinecraftForge.EVENT_BUS` (cliente); as animações ainda não existem,
  então por enquanto o nome do emote aparece sobre a hotbar.

![Roda](docs/img/roda.png)
![Organizar emotes](docs/img/editor-arrastando.png)

## Arte

A arte "Eclipse" (40 texturas) já está no mod; os fontes em camadas estão em `art/eclipse/`. Qualquer textura que faltar é desenhada em código nas cores do design. A lista do que desenhar,
com tamanhos, medidas e nomes, está em [`docs/ASSETS.md`](docs/ASSETS.md).

## Build

```bash
./gradlew spotlessApply build -x javadoc
```

Gradle com a convenção do GTNH (RetroFuturaGradle); precisa de Java 25 para o Gradle, 17 para compilar e 8 para rodar
o cliente (`./gradlew runClient`).
