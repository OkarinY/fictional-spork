# Arcus: PocketMorph x Real-Time Cobblemon (v2)

Quem entra no Smash (Real-Time Cobblemon) tem o PocketMorph desligado enquanto durar a sessao. Os outros jogadores nao sao afetados. Ao sair, o morph volta.

- Minecraft 1.21.1, Fabric, PocketMorph >= 2.2.0
- **Download:** `arcus_morphshowdown-2.2.1.jar` (botao de download na pagina do arquivo)
- Instalacao: apague o `arcus_morphshowdown-1.0.3.jar` da pasta `mods`, coloque este e reinicie.
- Codigo-fonte em `src-project/` (veja o README dentro para compilar).

## Novidade na 2.2.1 (correcao para servidor dedicado)
Corrige o PocketMorph travar o cliente (~1 FPS) num servidor dedicado com Cobblemon 1.8.x.
Causa: o PocketMorph cria no cliente um Pokemon de previa; no Cobblemon 1.8.x isso consulta o registro
`moveset_builders`, que e dado de servidor e nao chega ao cliente (vazio no servidor dedicado; no solo o
servidor integrado o preenche). O erro `Unknown MovesetBuilder id: cobblemon:wild` era engolido e repetido todo tick.
A correcao (so cliente) trata esse Pokemon de previa como "cliente" quando o registro esta vazio.
Inclui o comando de cliente `/morphdiag [especie]` (so diagnostico; grava `morphdiag.txt` na pasta do jogo).
Instalar no cliente (e no servidor, se quiser o Smash); no servidor a correcao nao faz nada.

## Novidade na 2.2.0
Quem esta morphado nao precisa ter um Pokemon em campo: ao apertar a tecla do Smash, o mod solta o
Pokemon do morph (self battler) automaticamente, inicia o Smash e desliga o PocketMorph so desse jogador.
Ao sair, o Pokemon e recolhido e o morph volta.

## Novidade na 2.2.0
Corrige o morph continuar aparecendo durante o Smash (dois Charizards, duas sombras, camera e movimento invertidos).
Agora o cliente esconde o morph e neutraliza as cameras do PocketMorph enquanto voce esta no Smash.
