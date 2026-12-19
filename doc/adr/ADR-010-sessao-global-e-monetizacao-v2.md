# ADR 010: Sessao de bloqueio global de 24h, anuncio rewarded e premium vitalicio

* **Status:** Aceito
* **Data:** 2026-12-17
* **Contexto:** Epicopo de monetizacao v2 (issues #18 a #25). Substitui parcialmente o ADR-004.

## Contexto e Problema
O modelo de lancamento limita o bloqueio global de nao contatos a sessoes de 24 horas
para usuarios gratuitos, com um anuncio rewarded por ativacao. Premium e compra unica vitalicia.

## Decisoes
1. Sessao modelada no dominio com `expiresAt` e `lastSeenAt`, em SharedPreferences.
2. Expiracao avaliada de forma preguiçosa na triagem. Nenhum alarme ou WorkManager.
3. Relogio efetivo = max(relogio, ultimo horario observado).
4. Renovacao limitada a 48 horas acumuladas.
5. Trial de 7 dias a partir do primeiro lancamento.
6. Anuncio rewarded concede somente ao dispensar sem recompensa cancelando.
7. Banner fixo removido. Remote Config controla duracao, trial e anuncios.
8. Billing usa `premium_lifetime`, reconciliacao ao abrir e acknowledge obrigatorio.
9. Bypass repetido desligado por padrao.
10. Eventos de analytics tipados, sem numero ou nome de contato.
11. `targetSdk` 37.

## Consequencias
### Positivas
* Regras testadas no dominio com relogio controlado.
* Triagem sem I/O sincronizado no caminho critico.

### Negativas / Limitacoes
* Aviso de expiracao pode atrasar ate a proxima abertura ou chamada.
* Troca manual de hora e mitigada, nao impedida.
