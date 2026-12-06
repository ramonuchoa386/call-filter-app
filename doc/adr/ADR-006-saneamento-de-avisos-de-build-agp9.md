# ADR 006: Saneamento dos Avisos de Build (AGP 9 e Kotlin 2.2)

- **Status:** Aceito
- **Data:** 2026-12-06
- **Contexto:** Branch `feat/implement-contact-search` (Projeto Call Filter)

---

## Contexto e Problema

Ao executar `./gradlew assembleDebug` o build passa (`BUILD SUCCESSFUL`), mas emite avisos de três origens: (1) opções e APIs do Android Gradle Plugin (AGP) 9.5.3 marcadas para remoção no AGP 10.0; (2) depreciações e mudanças de regra do compilador Kotlin 2.2.20; (3) sugestões de desempenho do Gradle.

Era necessário separar o que **precisa** ser resolvido (porque deixará de funcionar) do que **pode** ser resolvido (dívida técnica sem prazo de quebra), e registrar o que foi decidido.

O diagnóstico com `-Pandroid.debug.obsoleteApi=true` mostrou que as chamadas às APIs legadas `applicationVariants`, `testVariants` e `unitTestVariants` vêm do plugin `kotlin-android`, e não do código do projeto.

---

## Classificação dos Avisos

### 1. Obrigatórios (remoção anunciada no AGP 10.0)

| Aviso                                                                    | Causa                                      | Ação                                                                     | Status    |
| ------------------------------------------------------------------------ | ------------------------------------------ | ------------------------------------------------------------------------ | --------- |
| API `applicationVariants` / `testVariants` / `unitTestVariants` obsoleta | Plugin `kotlin-android`                    | Remover o plugin e migrar para o Kotlin embutido do AGP 9                | Resolvido |
| `android.builtInKotlin=false`                                            | Opt-out do Kotlin embutido                 | Remover a flag                                                           | Resolvido |
| `android.newDsl=false`                                                   | Opt-out do DSL novo                        | Remover a flag                                                           | Resolvido |
| `android.usesSdkInManifest.disallowed=false`                             | Flag de compatibilidade                    | Remover (padrão passa a `true`; o manifest não usa `<uses-sdk>`)         | Resolvido |
| `android.sdk.defaultTargetSdkToCompileSdkIfUnset=false`                  | Flag de compatibilidade                    | Remover (`targetSdk` já é explícito: 36)                                 | Resolvido |
| `android.enableAppCompileTimeRClass=false`                               | Flag de compatibilidade                    | Remover (padrão passa a `true`)                                          | Resolvido |
| `android.r8.optimizedResourceShrinking=false`                            | Flag de compatibilidade                    | Remover (sem efeito: build release sem minify/shrink)                    | Resolvido |
| `android.defaults.buildfeatures.resvalues=true`                          | Flag de compatibilidade                    | Remover (padrão passa a `false`; o projeto não usa `resValue`)           | Resolvido |
| `android.enableJetifier=true`                                            | Conversão de bibliotecas `android.support` | Remover após confirmar que nenhuma dependência usa `com.android.support` | Resolvido |

### 2. Opcionais resolvidos nesta branch (sem prazo de quebra imediato)

| Aviso                                                                                  | Causa                                                                  | Ação                                                                | Status    |
| -------------------------------------------------------------------------------------- | ---------------------------------------------------------------------- | ------------------------------------------------------------------- | --------- |
| `startActivityForResult` depreciado (`MainActivity.kt`)                                | API legada de Activity                                                 | `registerForActivityResult` + `StartActivityForResult`              | Resolvido |
| `PhoneNumberUtils.compare(Context, ...)` depreciado (`AndroidContactLookupAdapter.kt`) | API depreciada do framework                                            | Remover a chamada e usar a comparação padrão de `ContactLookupPort` | Resolvido |
| KT-73255 (`@IoDispatcher`, `@ApplicationContext`)                                      | Futura mudança do alvo padrão de anotações em parâmetros de construtor | Usar `@param:` explicitamente                                       | Resolvido |
| `excludeLibraryComponentsFromConstraints` (4x)                                         | `android.dependency.useConstraints=true`                               | Ver Passo 6 da execução; resolvido conforme o resultado do build    | Resolvido |

### 3. Opcionais não aplicados

| Item                                                                              | Motivo de não aplicar agora                                                                               | Como aplicar no futuro                                                                                                                        |
| --------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Configuration cache (sugestão do Gradle)                                          | Ganho de tempo de build; exige validar a compatibilidade de todos os plugins (Hilt, KSP, google-services) | Testar com `./gradlew assembleDebug --configuration-cache`; se passar, adicionar `org.gradle.configuration-cache=true` ao `gradle.properties` |
| `android.sync.suppressAgpWarnings=...`                                            | Esconde sinais de migração em vez de resolvê-los                                                          | Não recomendado                                                                                                                               |
| `android.uniquePackageNames=false`, `android.r8.strictFullModeForKeepRules=false` | Não geraram aviso; fora do escopo                                                                         | Revisar quando o AGP sinalizar depreciação                                                                                                    |

### 4. Achados adicionais (fora dos avisos do terminal)

| Achado                                                                                       | Local                      | Impacto                                                                                     | Recomendação                                                            |
| -------------------------------------------------------------------------------------------- | -------------------------- | ------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------- |
| Action `com.google.android.play.core.assetpacks.AssetPackService` no `CallScreeningService`  | `AndroidManifest.xml`      | Provável resto de cópia; não tem relação com a função do serviço                            | Remover a linha e validar o bloqueio de chamadas em dispositivo         |
| `google-services.json` com dois clientes (`com.example.callfilter` e `com.ramon.callfilter`) | `app/google-services.json` | O cliente `com.example.callfilter` ficou obsoleto após a troca do `applicationId` (ADR-005) | Remover o cliente antigo regenerando o arquivo pelo console do Firebase |
| Chave de API do Firebase em repositório público                                              | `app/google-services.json` | Chaves do Firebase não são segredos de servidor, mas ficam expostas                         | Restringir a chave por nome de pacote e SHA-1 no Google Cloud Console   |

---

## Decisões Tomadas

1. **Migração completa para o Kotlin embutido do AGP 9**, e não apenas a documentação das flags de compatibilidade (opção B). O plugin `kotlin-android` foi removido de `build.gradle.kts`, `app/build.gradle.kts` e `gradle/libs.versions.toml`. O bloco `kotlin { compilerOptions { ... } }` foi mantido, pois é o formato suportado. O projeto não usa `kapt`, apenas KSP, portanto não há migração de `kapt`.
2. **Remoção de `PhoneNumberUtils.compare`** em favor da comparação por dígitos já definida em `ContactLookupPort`, mantendo a regra no domínio e coberta por testes unitários.
3. **Uso de `@param:`** (e não da flag `-Xannotation-default-target`) para manter o comportamento atual sem alterar argumentos do compilador.
4. **Hilt permanece em 2.56.2** enquanto o build passar sem o plugin `kotlin-android`. A ação conhecida, caso o plugin do Hilt falhe com o AGP 9, é atualizar para a linha 2.59.x.
5. **Todas as mudanças ficaram numa única branch** (`feat/implement-contact-search`), em commits separados por causa, para permitir `git bisect` e reversão pontual.

---

## Consequências

### Positivas

- O build deixa de depender de APIs que serão removidas no AGP 10.0.
- Build mais simples e sem o risco de incompatibilidade entre AGP e `kotlin-android`.
- Saída de `assembleDebug` sem avisos do compilador Kotlin e do AGP.

### Negativas / Limitações

- A comparação de números bloqueados deixa de usar a heurística do framework (`PhoneNumberUtils.compare`), que aceitava correspondência parcial (por exemplo, número sem DDI contra número salvo com `+55`). Agora a comparação é exata por dígitos. Se o Android entregar ao serviço um número em formato nacional enquanto o bloqueio foi salvo em formato internacional, o bloqueio pode não casar. Recomenda-se validar com chamadas reais e, se necessário, evoluir `PhoneNumberNormalizer` com testes.
- A remoção do Jetifier assume que nenhuma dependência transitiva usa `com.android.support`. Uma nova dependência que dependa dela fará o build falhar.
- O resultado da solicitação de `ROLE_CALL_SCREENING` continua sem tratamento (comportamento idêntico ao anterior).

---

## Fontes

- [Migrar para o Kotlin embutido](https://developer.android.com/build/migrate-to-built-in-kotlin)
- [Novo DSL do AGP](http://developer.android.com/build/r/new-dsl)
- [KT-73255: alvo padrão de anotações](https://youtrack.jetbrains.com/issue/KT-73255)
- [Exemplo de migração para AGP 9 com bump do Hilt](https://github.com/Manabu-GT/DebugOverlay-Android/pull/211)
