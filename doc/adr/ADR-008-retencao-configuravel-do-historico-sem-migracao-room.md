# ADR 008: Retenção configurável do histórico sem migração Room

- **Status:** Aceito
- **Data:** 2026-12-10
- **Contexto:** Histórico de chamadas (Projeto Call Filter)

## Contexto e Problema

O histórico precisa de um limite de retenção configurável, mas a tabela `call_logs` já possui o timestamp necessário para identificar registros expirados. A configuração também deve funcionar em instalações existentes sem exigir alteração estrutural do banco.

## Decisões Tomadas

- Armazenar a retenção, em dias, no `SharedPreferences` existente, com opções fixas de 7, 30, 90 e 180 dias e padrão de 7 dias.
- Apagar registros expirados pela coluna `timestamp` ao registrar uma chamada, abrir o histórico ou salvar uma nova retenção.
- Manter o schema Room na versão 1: a funcionalidade não adiciona colunas nem altera entidades, portanto não requer migração.
- Preferir `SharedPreferences` a persistir a preferência no Room, evitando uma mudança de schema para um dado de configuração local.

## Consequências

- Em uma atualização, instalações sem a nova chave de preferência usam o padrão de 7 dias; registros antigos fora desse período são removidos quando a purga ocorrer.
- Atualizações sobre uma instalação com o mesmo identificador e assinatura do app mantêm o banco e as preferências existentes, sem uma migração Room.
