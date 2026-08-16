# Privacidade

O HUD nunca renderiza `X`, `Y`, `Z`, distância ou número de blocos.

O bridge reutiliza a resolução de localização do Cobblemon Spawn Alerts. O
resultado pode conter somente mundo, bioma ou um sinal categórico quando a
política permitir região/coordenada aproximada. `HIDDEN` não produz localização
nem sinal; `WORLD_ONLY` produz somente mundo; `BIOME` produz mundo e bioma.
Se a API de resolução não puder ser acessada, o bridge falha fechado e não
produz localização nem sinal.

O endpoint de perfil exige a mesma autenticação HMAC, `serverId`, CIDR e janela
de relógio do gateway. Ele consulta somente a identidade ativa do UUID recebido
e retorna uma projection mínima. Nenhum dado de outro jogador, segredo ou
economia é colocado na HUD.
