# Cobblemon Raid Dens

Auditoria de produção em 2026-08-14:

- JAR instalado: `cobblemonraiddens-fabric-0.11.6+1.21.1.jar`.
- Eventos expostos pela classe `com.necro.raid.dens.common.events.RaidEvents`:
  `RAID_DEN_SPAWN`, `RAID_JOIN`, `RAID_BATTLE_START` e `RAID_END`.
- O gateway não cria den, boss, batalha, participante ou recompensa.

`RaidDensBridge` correlaciona a vida da den por identidade do objeto e, quando
disponível, pelo ID/configuração do boss. A sidebar mostra apenas espécie, tier,
estado, participantes e mundo; não inventa dados não expostos pelos eventos.

Limitação conhecida: a API não fornece um evento público de atualização global
de participantes nem um ID explícito de instância em todos os eventos. O bridge
mantém a correlação segura durante a vida do objeto; se a versão mudar as
assinaturas, o provider fica indisponível e o gateway continua operacional.
Após restart, o bridge começa sem raids em memória e espera os próximos eventos;
a API auditada não oferece snapshot público confiável para reconstruir uma raid
já ativa sem inventar estado.
