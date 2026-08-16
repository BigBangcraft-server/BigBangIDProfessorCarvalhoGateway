# Operação

Configuração: `config/bigbangid_professorcarvalhogateway/config.json`.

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

Use `/pcgateway hud status` para diagnosticar sessões, alertas, provider de
raid, preferências, modos renderizados, cache, conflito de sidebar e falhas de
renderização. Use `/pcgateway reload` após alterar a configuração. Se outra
objective global ocupar `SIDEBAR`, o HUD recua sem enviar pacotes de remoção e
não destrói a sidebar concorrente; a ocorrência aparece no log como conflito.

Os contadores de renderização, mudanças de estado, cache hit/miss e falhas são
mantidos localmente pelo gateway e expostos pelo doctor; este projeto não
possui backend Prometheus/Micrometer para publicar métricas externas.

O `bigbang-minigames` instalado no Brainiac usa o objetivo `bbm_maze` em
`SIDEBAR` durante o Labirinto. Nesse intervalo o Radar recua, esquece a sessão
local sem enviar pacotes de remoção e recria sua objective quando a sidebar
fica livre.

Gates de produção: conferir o SHA do JAR anterior/novo, garantir um único JAR
carregável, reiniciar graciosamente, ler o log de startup e executar a bateria
manual de join, reconnect, spawn lifecycle, raid e preferências.

Bateria manual mínima:

1. Jogador vinculado entra, executa `/professor hud status` e compara
   Pokédex/Journey/Pesquisas com `/perfil`, `/conquistas` e `/pesquisas`.
2. Executa `auto`, `compacto`, `eventos` e `desligar`; verifica que `OFF` não
   recria a sidebar após um evento.
3. Com BBSA controlado, valida `SPAWNED -> IN_BATTLE -> CAPTURED` e
   `SPAWNED -> DESPAWNED`, incluindo chat, TTL e política HIDDEN/WORLD_ONLY/
   BIOME/REGION sem X/Y/Z.
4. Com Raid Dens controlado, valida spawn, join, batalha, vitória/derrota e
   retorno para um raro ainda ativo.
5. Inicia o Labirinto, confirma a recuada do Radar, encerra-o e confirma a
   retomada; repete durante disconnect/reconnect e após restart gracioso.
6. Simula indisponibilidade do endpoint; confirma último snapshot e eventos
   locais continuam renderizando sem erro de main thread.
