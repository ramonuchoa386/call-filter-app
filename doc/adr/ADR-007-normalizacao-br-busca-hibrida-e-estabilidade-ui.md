# ADR 007: Normalização de Números Brasileiros, Busca Híbrida de Contatos e Estabilidade de UI Edge-to-Edge

- **Status:** Aceito
- **Data:** 2026-12-06
- **Contexto:** Refinamento de Triagem, Busca de Contatos e Estabilidade Visual / Ciclo de Vida (Projeto Call Filter)

---

## Contexto e Problema

Após a evolução do aplicativo para Room Database, Hilt, Jetpack Compose e monetização com AdMob, testes em uso real e em dispositivo físico (Android 16 / API 36) evidenciaram três pontos críticos:

1. Números telefônicos brasileiros chegam e são armazenados em formatos variados (ex.: com `+55`, prefixo de operadora, formatação com espaços/parênteses/hífen ou sem DDD), exigindo avaliação canônica consistente na triagem de chamadas (`CallScreeningServiceImpl`) e na comparação com contatos bloqueados.
2. A busca de contatos do dispositivo precisava combinar correspondência exata/normalizada e busca textual em memória/agenda com baixa latência e cobertura de testes automatizados (incluindo Robolectric).
3. Com layout edge-to-edge ativo e `AdView` hospedado via `AndroidView` no Compose, ocorreram problemas de legibilidade na barra de status clara, perda/intermitência de exibição do banner após recriação/retorno ao ciclo de vida e falta de visibilidade de logs diagnósticos durante testes de chamada.

---

## Decisões Tomadas

1. **Normalização e Equivalência Canônica no Domínio (`PhoneNumberNormalizer`):**
   - Centralizar a extração de dígitos e regras de equivalência de números brasileiros no domínio puro em Kotlin (`PhoneNumberNormalizer`), sem dependências do SDK Android.
   - Avaliar números explicitamente bloqueados por equivalência normalizada antes da regra global de bloqueio de desconhecidos (`CallSettings.shouldBlock` e `EvaluateCallUseCase`).

2. **Busca Híbrida de Contatos com Cobertura de Testes:**
   - Evoluir `AndroidContactLookupAdapter` e `BlockedContactsViewModel` para suportar busca híbrida de contatos com _debounce_ e testes unitários/Robolectric (`PhoneNumberNormalizerTest`, `AndroidContactLookupAdapterTest`, `BlockedContactsViewModelTest`).

3. **Edge-to-Edge Explícito, Insets e Ciclo de Vida do Banner AdMob:**
   - Configurar `enableEdgeToEdge` com `SystemBarStyle.light` em `MainActivity` para garantir contraste legível dos ícones da barra de status sobre fundos claros.
   - Aplicar `statusBarsPadding`, `consumeWindowInsets` e `imePadding` adequadamente nas telas Compose (`MainScreen`, `BlockedContactsScreen`, `HistoryScreen`, `SettingsScreen`) para evitar sobreposição com barras do sistema e teclado.
   - Vincular o `AdView` em `AdBannerView` ao ciclo de vida via `LocalLifecycleOwner` e `DisposableEffect` (`onResume`, `onPause`, `onDestroy`) para evitar estados presos ou vazamento de recursos.
   - Adicionar logs explícitos em `CallScreeningServiceImpl` para diagnóstico em tempo real via `logcat`.

---

## Consequências

### Positivas

- **Maior Precisão no Bloqueio:** Números formatados de formas distintas passam a ser reconhecidos de maneira previsível durante a triagem.
- **Melhor Experiência Visual e de Ciclo de Vida:** Barra de status legível, comportamento previsível com IME/insets e gerenciamento limpo do `AdView` entre transições de tela e reaberturas.
- **Diagnóstico Mais Rápido:** Logs explícitos em `CallScreeningServiceImpl` facilitam a validação de chamadas recebidas no dispositivo.

### Negativas / Limitações

- Regras de formatação/normalização telefônica exigem atenção contínua a variações regionais ou de operadora para evitar falsos positivos/negativos.
- Acoplamento de observadores de ciclo de vida na camada Compose exige manter a compatibilidade de imports (`LocalLifecycleOwner` e `WindowInsets` modifiers) conforme as versões das bibliotecas AndroidX.
