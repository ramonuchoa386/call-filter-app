# ADR 009: Pipeline CI/CD e Releases

- **Status:** Aceito
- **Data:** 2026-12-16
- **Contexto:** Branch `feat/ci-improvements` (Projeto Call Filter)

---

## Contexto e Problema

O projeto já possuía testes unitários e gates de cobertura JaCoCo, mas o workflow de CI não validava o conjunto completo nem produzia artefatos de maneira padronizada. Também não havia um fluxo versionado para builds de release assinados, validação manual de release ou hook local antes do push.

A esteira deve manter a ferramenta de build atual e documentar separadamente o que pode ser publicado automaticamente neste momento.

---

## Decisões Tomadas

1. **Toolchain fixa:** JDK 21, Gradle Wrapper 9.6.0, Android API 36 (`compileSdk` e `targetSdk`), `applicationId = "com.ramon.callfilter"` e Robolectric 4.16.1.
2. **CI com job único `test-and-build`:** o workflow executa `./gradlew check assembleDebug --stacktrace`. A task `check` já depende de `verifyDomainCoverage` e `verifyViewModelCoverage`, portanto testes, gates JaCoCo e build debug são validados pelo mesmo job.
3. **Artefato debug limitado:** pushes na branch `develop` publicam `app/build/outputs/apk/debug/app-debug.apk` com retenção de 1 dia. Pull requests não geram esse artefato.
4. **Release assinada:** tags `v*` ou execução manual disparam `assembleRelease bundleRelease`, com chaves restauradas por secrets e IDs de AdMob de produção fornecidos por variables.
5. **Distribuição de release:** o workflow publica APK e AAB na GitHub Release, junto com um arquivo `checksums.sha256`.
6. **Google Play Store:** a ação `r0adkll/upload-google-play` está comentada em `.github/workflows/release.yml`. Ela só será habilitada após o primeiro upload manual do aplicativo na Play Console e o cadastro do secret `PLAY_STORE_SERVICE_ACCOUNT_JSON` no environment `release`.
7. **Hook local versionado:** `.githooks/pre-push` executa `./gradlew testDebugUnitTest` antes do push e pode ser bypassado emergencialmente com `SKIP_PRE_PUSH=1`.
8. **Dependências automatizadas:** o Dependabot atualiza Gradle e GitHub Actions semanalmente, com grupos para AndroidX, Firebase/Google Play Services e Dagger Hilt.

---

## Consequências

### Positivas

- Branch protection pode exigir um único check estável da esteira Android.
- Testes e cobertura são executados antes do APK debug ser produzido.
- Releases ficam reproduzíveis e seus artefatos podem ser verificados por checksum.
- Desenvolvedores podem executar o mesmo gate local mais próximo do CI.

### Negativas / Limitações

- O build de release só é possível com keystore e credenciais configuradas no GitHub Actions.
- A Play Store não recebe publicação automática até o primeiro upload manual e a configuração da conta de serviço.
- Os testes unitários locais não substituem validações em dispositivo físico para o serviço de triagem de chamadas.

---

## Uso

- CI: abra o workflow **Android CI (Testes, Cobertura & Build)** em pull requests e pushes para `main` ou `develop`.
- Release: crie uma tag `v*` ou execute manualmente **Release (APK/AAB Assinados)**.
- Dry-run: execute manualmente **Release (dry-run)** com o environment `release` configurado.
- Hook: execute `./.githooks/install.sh` uma vez em cada clone local.
