# Radar do Professor

O `Professor HUD` é uma sidebar contextual individual do mod
`bigbangid_professorcarvalhogateway`.

Preferências:

- `/professor hud auto`: normal/pesquisa e eventos prioritários.
- `/professor hud compacto`: normal com menos linhas.
- `/professor hud eventos`: somente spawn/raid.
- `/professor hud desligar`: remove a sidebar e não a recria.
- `/professor hud status`: estado local do HUD.

A prioridade é `RAID (100) > RARE_SPAWN (80) > ANNOUNCEMENT (60) >
RESEARCH (20) > NORMAL (0)`. Resultados de spawn e raid permanecem pelo valor
de `resultDisplaySeconds` (o padrão é oito segundos) e depois retornam ao
próximo estado relevante.

O HUD não mostra moedas, gems, rewards, coordenadas ou distância. A jornada,
conquistas e pesquisas continuam sob autoridade do Professor Carvalho; o
gateway mantém apenas um snapshot resumido com TTL.
