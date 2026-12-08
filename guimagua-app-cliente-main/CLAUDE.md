# CLAUDE.md — Guia do Desenvolvedor & Instruções para Assistente AI

Este repositório faz parte do ecossistema **Guimágua** (construção, remodelação e manutenção de piscinas).

---

## Comandos Principais

### Android / Kotlin
- **Build:** `./gradlew assembleDebug` (no Windows: `gradlew.bat assembleDebug`)
- **Lint:** `./gradlew lint`
- **Testes Unitários:** `./gradlew testDebugUnitTest`

---

## Diretrizes Principais de Desenvolvimento

1. **Regras Gerais:** Consultar [`AGENTS.md`](file:///C:/Projects/Escola/guimagua-app-cliente-main/guimagua-app-cliente-main/AGENTS.md).
2. **Modelo de Dados:** Consultar [`docs/modelo-dados.md`](file:///C:/Projects/Escola/guimagua-app-cliente-main/guimagua-app-cliente-main/docs/modelo-dados.md).
3. **Decisões em Vigor:** Consultar [`docs/decisoes.md`](file:///C:/Projects/Escola/guimagua-app-cliente-main/guimagua-app-cliente-main/docs/decisoes.md).
4. **Prompt de Arranque de Módulo:** Consultar [`docs/prompt-arranque.md`](file:///C:/Projects/Escola/guimagua-app-cliente-main/guimagua-app-cliente-main/docs/prompt-arranque.md).

---

## Convenções de Código & Idioma

- **Código:** 100% em inglês (variáveis, funções, classes, campos Firestore).
- **Comentários:** Em Português (PT-PT) a explicar regras de negócio, validações e limpeza de efeitos.
- **Interface do Utilizador (UI):** 100% em Português (PT-PT).
- **Formatos de Data/Hora:** Fuso horário `Europe/Lisbon`, formatação PT-PT.
- **Estilo de Nomes no Firestore:** `snake_case` minúsculas para campos e enums.
