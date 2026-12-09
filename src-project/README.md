# Arcus: PocketMorph x Real-Time Cobblemon (v2, simples)

**Regra unica:** quem entra no Smash tem o PocketMorph **desligado por completo** enquanto durar a sessao.
Os outros jogadores continuam com o morph normal. Ao sair do Smash, o morph volta.

## O que o mod faz (so servidor, sem codigo de cliente)
1. `Smash.start` termina e a sessao esta ativa -> guarda o morph do jogador, remove, manda todos os clientes esquecerem.
2. Durante o Smash -> o PocketMorph nao consegue aplicar morph nesse jogador (mixins travam `upsert`).
3. `Smash.end` termina (ou rede de seguranca por tick) -> reaplica o morph guardado.
4. Se o jogador sair do servidor no meio, o morph salvo em disco e preservado e volta no login.

## Como compilar
1. Coloque em `libs/` os jars: PocketMorph, Real-Time Cobblemon e Cobblemon (fabric, 1.21.1).
2. `./gradlew build`  (Windows: `gradlew.bat build`)
3. O jar fica em `build/libs/arcus_morphshowdown-2.0.0.jar`.
4. Remova o jar antigo (1.0.3) da pasta mods antes de usar este. Mesmo mod id.
