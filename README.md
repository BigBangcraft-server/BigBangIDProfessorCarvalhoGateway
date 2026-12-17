# BigBang ID & Professor Carvalho Gateway

Mod **Fabric exclusivamente de servidor** (Minecraft 1.21.1, Java 21) que vincula
a conta Minecraft ao **Professor Carvalho** e envia dados do BigMonCraft para a
API do Professor Carvalho **somente por HTTP de saída** (outbound).

O mod não contém token do Discord, credenciais de PostgreSQL ou Redis, não abre
nenhuma porta HTTP no servidor Minecraft e não expõe comandos remotos
arbitrários. O protocolo atual é a versão `1`.

> Índice da documentação: [arquitetura](docs/architecture.md) ·
> [protocolo](docs/protocol.md) · [configuração](docs/configuration.md) ·
> [segurança](docs/security.md) · [instalação](docs/installation.md) ·
> [HUD/Radar](docs/professor-hud.md) · [runbook operacional](docs/operations-runbook.md)

---

## O que o mod faz

### 1. Vinculação de identidade (BigBang ID)

- O jogador gera um código `CARVALHO-XXXXXXXX` no Discord (`/vincular`) com ao
  menos 40 bits de entropia e expiração de 10 minutos; a API armazena somente
  `HMAC-SHA256(IDENTITY_LINK_CODE_PEPPER, código normalizado)`, nunca o código.
- No jogo, `/professor vincular <código>` normaliza o código (comprimento,
  espaços e maiúsculas) e envia o pedido assinado, sem spool, retornando à
  thread do servidor de forma assíncrona. O código nunca é registrado em log.
- O mod mantém apenas um **cache local mínimo** de jogadores vinculados
  (`linked-players-cache.json`); a API é a autoridade de identidade. O cache
  nunca contém Discord ID, código de vinculação, saldo ou dados de Pokémon.

### 2. Gateway de eventos com spool em disco

- Eventos são gravados em disco **antes** do envio (spool com escrita atômica),
  com retry exponencial de 1 a 300 segundos, jitter configurável e limite de
  requisições em voo. Heartbeats pendentes são coalescidos.
- Respostas `2xx` só removem um evento quando `accepted=true` e o `eventId`
  coincide. Erros de rede/timeout/408/425/429/5xx são tentados novamente;
  assinatura, schema, protocolo e conflito de evento vão para **dead-letter**;
  arquivos inválidos ou vencidos são isolados em **quarantine**.
- Eventos publicados: `gateway.started`, `gateway.stopping`,
  `gateway.heartbeat`, `player.session.started`, `player.session.ended`,
  `identity.link.completed`, `player.profile.snapshot`,
  `pokemon.capture.completed` e `pokemon.evolution.completed`.
  Tipos futuros ficam [reservados](docs/future-events.md) e o mod **não**
  publica eventos de spawn (o Cobblemon Spawn Alerts permanece independente).

### 3. Snapshot de perfil

- O perfil é coletado de forma assíncrona após a vinculação, cinco segundos
  após a entrada, por `/professor sincronizar` e no intervalo configurado
  (padrão 5 minutos). Moedas são strings decimais; falha de um módulo deixa
  somente aquele módulo indisponível.
- O snapshot inclui nome/UUID interno, rank quando fornecido, economia
  (moedas/gemas), profissões e os campos seguros da equipe/pokédex do
  Cobblemon. **IP, coordenadas, inventário, mensagens, IVs, EVs, golpes e
  itens segurados nunca são enviados.**

### 4. Radar do Professor (HUD)

Sidebar contextual individual por jogador, renderizada por pacotes sem alterar
o scoreboard global do servidor, com linhas estáveis e atualização incremental.

**Preferências** (persistidas por jogador):

| Comando | Modo |
|---|---|
| `/professor hud auto` | normal/pesquisa + eventos prioritários |
| `/professor hud compacto` | normal com menos linhas |
| `/professor hud eventos` | somente spawn/raid |
| `/professor hud desligar` | remove a sidebar e não a recria |
| `/professor hud status` | estado local do HUD |

**Prioridade de exibição**: `RAID (100) > RARE_SPAWN (80) > MARCO/MILESTONE (70)
> ANÚNCIO (60) > "QUASE LÁ!" de conquistas (50) > RESEARCH (20) > NORMAL (0)`.

- **Rare spawns**: lê o lifecycle do Cobblemon Spawn Alerts (por reflexão),
  com política de privacidade `HIDDEN`/`WORLD_ONLY`/`BIOME`/`REGION`. O HUD
  **nunca** renderiza X/Y/Z, distância ou número de blocos.
- **Raid Dens**: conecta-se por reflexão aos eventos reais do Cobblemon Raid
  Dens (`RAID_DEN_SPAWN`, `RAID_JOIN`, `RAID_BATTLE_START`, `RAID_END`), com
  extração de HP do boss; o mod não cria den, boss, batalha ou recompensa.
- **Marcos (milestones)**: popup comemorativo em 100, 500 e 1.000 capturas.
- **Actionbar de proximidade**: medidor de sinal categórico (`📡 Sinal`)
  exibido na actionbar somente quando a política de privacidade permitir
  sinal de região — nunca revela coordenadas.
- **Filtros e watchlist**: `/professor radar filtro <categoria>` (shinies,
  lendários, míticos, ultrabeasts, paradox, raros) e
  `/professor watchlist <espécie>`, persistidos por jogador.
- **Chat contextual**: anúncios de spawn raro (importância ≥ 3) e início/fim
  de raid.
- **Conflito de sidebar**: se outro objective global ocupar `SIDEBAR` (ex. o
  `bbm_maze` do minigame Labirinto), o Radar recua sem enviar pacotes de
  remoção e retoma quando a sidebar fica livre.
- O HUD não mostra moedas, gemas, rewards, coordenadas ou distância. Jornada,
  conquistas e pesquisas continuam sob autoridade do Professor Carvalho; o
  gateway mantém apenas um snapshot resumido com TTL.

### 5. GUI de navegação

`/professor` (ou `/professor gui`) abre os controles de Radar & Filtros,
Pesquisas, Conquistas, Jornada e Raids, além do ciclo de modos do HUD. Com a
API de celular do Big Minecraft Addons disponível no servidor e no cliente,
os controles aparecem no celular. Sem ela, o menu original em inventário é
mantido. As preferências e as ações continuam sendo administradas pelo gateway.

### 6. Diagnóstico operacional

`/pcgateway status` resume estado do gateway, jogadores vinculados, eventos
pendentes, dead-letter e métricas do HUD. Veja o
[runbook operacional](docs/operations-runbook.md).

---

## Requisitos e build

- Java 21 e Gradle (wrapper incluso).
- Minecraft **1.21.1** com Fabric Loader `>=0.16.9` e Fabric API
  (`fabric.mod.json` declara as dependências; Cobblemon, BigBangEssentials,
  Cobblemon Spawn Alerts e Cobblemon Raid Dens são **sugeridos/opcionais**).

```bash
./gradlew clean check build
```

O JAR remapeado fica em
`build/libs/bigbangid-professorcarvalho-gateway-fabric-<versão>+1.21.1.jar`.
Copie-o para a pasta `mods/` de um servidor Fabric 1.21.1. Consulte
[a instalação](docs/installation.md) e a
[validação local controlada](docs/controlled-local-validation.md).

---

## Configuração

Arquivo: `config/bigbangid_professorcarvalhogateway/config.json`
(gerado automaticamente na primeira execução). O **segredo nunca fica no
JSON**: use a variável de ambiente `PROFESSOR_GATEWAY_SHARED_SECRET`
(recomendado, ex. `openssl rand -hex 32`) ou o arquivo `gateway.secret` com
permissões restritas. Sem segredo válido (≥ 32 bytes) o gateway inicia em
`DEGRADED` e o Minecraft continua funcionando.

Seções principais: `spool` (retry, limites), `profiles` (sincronização),
`events` (ativação de tipos) e `hud`:

```json
"hud": {
  "enabled": true,
  "defaultMode": "AUTO",
  "refreshIntervalTicks": 20,
  "profileCacheSeconds": 60,
  "resultDisplaySeconds": 8,
  "showResearch": true,
  "showAchievements": true,
  "showPokedex": true,
  "showRareSpawns": true,
  "showRaids": true
}
```

Recarregue com `/pcgateway reload`. Com `requirePrivateAddress` ativo, o
endereço da API deve apontar para a rede privada WireGuard. Detalhes em
[configuração](docs/configuration.md).

---

## Comandos

### Jogador

| Comando | Ação |
|---|---|
| `/professor` ou `/professor gui` | abre os controles do Professor |
| `/professor vincular <código>` | vincula a conta ao Professor Carvalho |
| `/professor sincronizar` | atualiza a ficha de treinador |
| `/professor perfil` | resumo local da ficha |
| `/professor radar filtro <categoria>` | alterna categoria de alerta (shinies, lendarios, miticos, ultrabeasts, paradox, raros) |
| `/professor watchlist <especie>` | adiciona/remove espécie na watchlist |
| `/professor hud <auto\|compacto\|eventos\|desligar\|status>` | controla o Radar |
| `/professor status` | estado local do gateway |
| `/professor ajuda` | lista os comandos |
| `/bigbangid` | alias de `/professor` |

### Administração (permissão 3)

| Comando | Ação |
|---|---|
| `/pcgateway status` | estado geral + métricas do HUD |
| `/pcgateway hud status` | diagnóstico do Radar (sessões, providers, cache, conflitos) |
| `/pcgateway reload` | recarrega a configuração |
| `/pcgateway queue` | eventos pendentes |
| `/pcgateway deadletter` | eventos em dead-letter |
| `/pcgateway retry` | reprocessa a fila |
| `/pcgateway test` | enfileira heartbeat de teste |

---

## Protocolo e segurança

- Base `/v1/gateway`: `POST /events`, `/identity/link`, `/profiles` e
  `/hud/profile` (além do heartbeat). Todo corpo é JSON UTF-8 com headers
  `X-Professor-Server`, `X-Professor-Timestamp`, `X-Professor-Request-Id`,
  `X-Professor-Gateway-Version: 1` e `X-Professor-Signature`.
- Assinatura **HMAC-SHA256** hexadecimal sobre
  `METHOD\nPATH\nSERVER_ID\nTIMESTAMP\nREQUEST_ID\nGATEWAY_VERSION\nSHA256_BODY`
  (bytes exatos enviados, sem normalizar/reserializar). `requestId` muda por
  tentativa; `eventId` é estável (idempotência); timestamp tolera 60 s.
- Comparação de assinatura em tempo constante; segredo ≥ 32 bytes nunca é
  impresso. O vetor dourado compartilhado com o bot TypeScript está em
  [`contracts/gateway-v1.json`](contracts/gateway-v1.json) e é validado por
  teste.
- O spool é confinado ao diretório de configuração, usa escrita temporária +
  renomeação atômica e isola arquivos inválidos. Não há porta HTTP aberta,
  nem token Discord, PostgreSQL ou Redis no mod. Veja
  [segurança](docs/security.md) e [protocolo](docs/protocol.md).

---

## Integrações (opcionais)

| Mod | Papel no gateway |
|---|---|
| **BigBangEssentials** | fachada pública `BigBangEssentialsApiProvider` para moedas, gemas e profissões (rank/playtime quando houver fonte estável). Sem acesso a banco/repositório. |
| **Cobblemon** | equipe e pokédex no snapshot; eventos de captura e evolução por reflexão. Compilado contra Cobblemon 1.7.3. |
| **Cobblemon Spawn Alerts** | lifecycle de spawn raro para o Radar (somente leitura), com resolução de localização respeitando a política de privacidade. |
| **Cobblemon Raid Dens** | eventos de raid para o Radar (somente leitura), com correlação por identidade do objeto e HP do boss. |

Sem esses mods o gateway continua operacional e reporta os módulos como
indisponíveis. Detalhes em
[bigbangessentials](docs/bigbangessentials-integration.md),
[cobblemon](docs/cobblemon-integration.md),
[spawn alerts](docs/professor-hud-privacy.md) e
[raid dens](docs/raiddens-integration.md).

---

## Estrutura do projeto

```text
src/main/java/.../professorcarvalho/
├── BigBangIdProfessorGatewayMod.java   # entrypoint (DedicatedServerModInitializer)
├── lifecycle/GatewayRuntime.java       # orquestração: start/tick/shutdown/link/sync
├── config/                             # GatewayConfig + loader + SecretProvider
├── gateway/                            # GatewayClient, GatewayEvent, GatewayResponse
├── identity/                           # LinkedPlayerCache (cache local mínimo)
├── profile/                            # PlayerProfileCollector (snapshot)
├── spool/                              # FileEventSpool, SpoolProcessor, RetryPolicy
├── security/                           # HmacSigner, SecureComparison
├── util/                               # UuidV7Generator
├── integration/                        # bridges BigBangEssentials/Cobblemon/SpawnAlerts/RaidDens
└── professor/
    ├── hud/                            # ProfessorHudService/Model/Renderer, providers,
    │                                   # ContextEngine, ProximityActionbar, preferências
    └── gui/                            # ProfessorMenu (Chest GUI)
```

---

## Testes

```bash
./gradlew clean check build
```

A suíte (JUnit 5) cobre o vetor dourado HMAC, shape da API do
BigBangEssentials, prioridades/TTLs do HUD, privacidade de localização,
renderização, preferências e o spool com retries/dead-letter. Detalhes em
[testes](docs/testing.md).

---

## Estado

Versão `0.1.1`. MVP executável validado localmente: boot Fabric sem os mods
opcionais, modo `DEGRADED` sem segredo, fluxo de vinculação, spool com retry e
persistência, e o Radar do Professor com spawn/raid/privacy. O fluxo com conta
Discord e jogador Cobblemon reais ainda requer um ambiente de teste com esses
serviços e **não autoriza deploy de produção** (veja a
[validação local controlada](docs/controlled-local-validation.md)).
