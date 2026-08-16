# Arquitetura do Professor HUD

```text
ProfessorHudService
  -> ProfessorHudModel
     -> NormalHudProvider / RareSpawnHudProvider / RaidHudProvider
        -> ProfessorHudState
           -> ProfessorHudRenderer (pacotes individuais)
```

O renderer não consulta APIs de jogo nem faz I/O. Ele envia uma objective
sintética por pacotes ao jogador, com linhas estáveis e atualização incremental.
O scoreboard global do servidor não é alterado.

O BBSA é lido somente pelo lifecycle tracker existente. O Raid Dens é conectado
por reflexão aos eventos reais da versão instalada, preservando o mod como
autoridade do gameplay. O tráfego de perfil é POST outbound autenticado pelo
protocolo HMAC existente em `/v1/gateway/hud/profile`.

O ciclo do HUD ocorre no fim da tick do servidor, no intervalo configurado;
HTTP, cache e parsing ficam fora da main thread.

A seleção global de raid/spawn é calculada uma vez por revisão e janela curta;
os jogadores só aplicam preferência e projection, evitando ranking repetido por
jogador. O renderer usa `BlankFormat` para não exibir a coluna numérica do
scoreboard e só reenvia linhas alteradas.
