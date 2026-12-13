# MyHealth Android

Aplicativo Android pessoal em **Kotlin + Jetpack Compose** integrado ao **Health Connect** (Samsung Health / Galaxy Watch) com um **Coach de IA** para análise diária de sono, recuperação, atividade física e composição corporal.

## Funcionalidades

- **Dashboard de Saúde**: leitura via Health Connect de passos, distância, calorias, sono (duração e estágios Deep/REM), frequência cardíaca (média/repouso), HRV, SpO2, VO2 max, composição corporal (peso, gordura, massa magra, BMR) e hidratação.
- **Coach de IA**:
  - **Briefing diário** com janelas configuráveis (`1d`, `7d`, `14d`, `30d`), check-in subjetivo por tags e separação entre treino de força/musculação e cardio/NEAT.
  - **Chat contextual** com acesso às métricas da janela selecionada e histórico local.
- **Registro de Treinos por Foto (OCR)**: extração de texto no dispositivo via **Google ML Kit** a partir de fotos do quadro de treino, com histórico salvo por data em **Room** e enviado ao Coach.
- **Atualização no App**: verificação e download de novos APKs diretamente via **GitHub Releases** na aba *Config*.

## Privacidade e LGPD

- **100% local-first**: não há backend próprio, servidor intermediário nem telemetria. Seus dados de saúde, histórico de chat, treinos e configurações ficam armazenados apenas no aparelho (`Room` e `DataStore`).
- **BYOK (*Bring Your Own API Key*)**: o envio de contexto para análise de IA ocorre diretamente do seu aparelho para o endpoint configurado por você (ex.: OpenCode Go), usando sua própria chave de API.

## Aviso Médico

Este aplicativo tem caráter exclusivamente informativo e de acompanhamento pessoal de bem-estar e performance física. **Não substitui orientação, diagnóstico ou acompanhamento médico profissional.**

## Build e CI

- **Requisitos**: Android Studio / JDK 17 / Gradle 8.11.1 (`minSdk = 26`, `targetSdk = 35`).
- **GitHub Actions**: o workflow [build-apk.yml](.github/workflows/build-apk.yml) roda testes unitários e gera o APK em tags `v*` ou execução manual (`workflow_dispatch`), utilizando keystore fixa via GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).

## Licença

Distribuído sob a licença [MIT](LICENSE).
