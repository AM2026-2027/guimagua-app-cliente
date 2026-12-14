# Guimágua Smart Pool — App Cliente (Android): regras de engenharia

Regras para qualquer agente de IA (Claude Code, Gemini, outros) e para qualquer pessoa que trabalhe neste repositório.
Atua como Engenheiro Android Sénior. Em caso de conflito entre este ficheiro e outro documento, este ficheiro prevalece; se o conflito for relevante, pára e pergunta.

## 1. Contexto do produto

- **Guimágua**: empresa de construção, remodelação e manutenção de piscinas.
- **Esta app (App Cliente)** é a app dos proprietários das piscinas: conta do cliente ligada à ficha do backoffice, as suas piscinas, valores da água em tempo real e alertas (RF-CLI01), próxima visita, pedidos de assistência (RF-CLI02) e relatórios das visitas com PDF (RF-CLI03).
- **Ecossistema**: Backoffice Web (só `admin`), **App Guimágua** (técnicos e comerciais, outro repositório) e esta app. Todos partilham o **mesmo projeto Firebase** (`guimagua-app`: Auth, Cloud Firestore e Storage).
- **A documentação vive no repositório do backoffice** ([`AM2026-2027/guimagua-web-backoffice`](https://github.com/AM2026-2027/guimagua-web-backoffice), pasta `docs/`). Quando os repositórios estão lado a lado na mesma pasta, o caminho local é `../guimagua-web-backoffice/docs/`.
  - `docs/modelo-dados.md`: modelo de dados oficial (coleções e campos);
  - `docs/decisoes.md`: decisões tomadas (D-xx);
  - `docs/05-app-cliente/`: ecrãs, regras, dados, testes e limitações desta app; protótipos em `docs/05-app-cliente/prototipos/`;
  - `docs/01-requisitos/requisitos.md` (RF-CLI), `docs/02-arquitetura/` (apps, sequências, estados), `docs/03-dados/` (validações, regras, índices);
  - `docs/10-manuais/cliente.md` e `docs/09-testes/teste-final.md`.
- **Precedência:** `AGENTS.md` > `docs/decisoes.md` > `docs/modelo-dados.md` > cards do Trello, protótipos e diagramas. Quando um card ou diagrama contradiz uma decisão, prevalece a decisão.

## 2. O que já existe na `main` (ler antes de propor)

- Projeto Gradle com catálogo de versões em `gradle/libs.versions.toml` (as mesmas versões da App Guimágua); módulo único `:app`; package `pt.guimagua.cliente`; `minSdk` 26, `targetSdk` 37.
- `GuimaguaClienteApp` (`@HiltAndroidApp`) e `MainActivity` (`@AndroidEntryPoint`).
- `core/di/FirebaseModule.kt`: fornece `FirebaseAuth`, `FirebaseFirestore` (cache persistente) e `FirebaseStorage`.
- `core/time/LisbonTime.kt`: datas em `Europe/Lisbon` e formatação PT-PT.
- `domain/model/UserRole.kt`: perfis das contas com conversão de e para os valores do Firestore.
- `ui/`: tema Guimágua (D-03) e navegação (`GuimaguaNavHost`, `Routes`).
- **Funcionalidades implementadas** (descritas em `docs/05-app-cliente/README.md`): criar conta, confirmar o email, ligação à ficha pelo email e dados iniciais (`ui/auth/`); separadores Início com o estado da água, alertas e a próxima visita (`ui/pools/`), Serviços com os pedidos (`ui/requests/`), Piscinas com o histórico e o relatório em PDF (`ui/reports/`) e Perfil com os dados de faturação (`ui/profile/`). 76 testes unitários.
- `scripts/check-layers.sh`: verificação das fronteiras entre camadas (corre também no CI).

## 3. Grupos, branches e fronteiras

Os módulos da App Cliente pertencem ao **Grupo B**, salvo indicação em contrário do product owner (nesse caso usa-se `feat/a-*` e o branch `grupo-a`).

| Módulo | Requisito | Branch | Pacote da feature |
|---|---|---|---|
| conta-cliente | registo, login | `feat/b-conta-cliente` | `ui/auth/`, `data/auth/` |
| telemetria | RF-CLI01 | `feat/b-telemetria` | `ui/pools/`, `domain/telemetry/` |
| pedidos | RF-CLI02 | `feat/b-pedidos` | `ui/requests/`, `domain/requests/` |
| relatorios | RF-CLI03 | `feat/b-relatorios` | `ui/reports/`, `domain/reports/`, `data/reports/` |
| navegacao-perfil | separadores, dados de faturação | `feat/b-navegacao-perfil` | `ui/home/`, `ui/profile/` |

**Fluxo Git:** `feat/<a|b>-<modulo>` → PR para `grupo-<a|b>` → PR de `grupo-<a|b>` para `main`.

- **Nunca trabalhar diretamente** em `main`, `grupo-a` ou `grupo-b`, nem fazer push para esses branches; só entram alterações por PR. As rulesets do GitHub exigem PR e o check `lint-build`.
- **Criar um branch de funcionalidade** a partir do branch do grupo atualizado: `git switch grupo-b` → `git pull` → `git switch -c feat/b-<modulo>`. Um módulo por PR; branches curtos.
- **Sincronização:** cada merge na `main` abre automaticamente os PR `main` → `grupo-a` e `main` → `grupo-b` (`.github/workflows/sync_groups.yml`).
- **Alterações a ficheiros partilhados:** branch `chore/<descricao>` a partir da `main`, PR direto para a `main`.
- **CI** (`.github/workflows/ci.yml`, job `lint-build`): fronteiras de camadas, Android lint, testes unitários e `assembleDebug`. Só se faz merge com a CI verde.
- **Ficheiros partilhados (não alterar sem autorização explícita):**
  - código: `GuimaguaClienteApp.kt`, `MainActivity.kt`, `core/*`, `domain/model/*`, `data/firestore/*`, `ui/theme/*`, `ui/navigation/*`, `ui/components/*`;
  - configuração: `build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts`, `gradle/*`, `gradle.properties`, `.gitattributes`, `.github/*`, `scripts/*`;
  - agentes: `AGENTS.md`, `CLAUDE.md`, `.claude/*`.

  Se a tarefa exigir uma dependência nova ou alterar um ficheiro partilhado: **pára e justifica antes de mexer**.
- **Nunca** pôr no Git pastas do Android Studio (`.idea/`), cópias do repositório dentro de subpastas, `google-services.json` nem `local.properties`.

## 4. Modelo de dados

- A fonte de verdade é `docs/modelo-dados.md` do backoffice. A App Cliente usa sobretudo `users`, `clients`, `pools`, `pool_telemetry`, `pool_readings`, `tickets`, `appointments`, `settings/alert_thresholds` e `settings/counters` (número de cliente).
- Campos em inglês `snake_case` no Firestore e `camelCase` no Kotlin, ligados com `@get:PropertyName` / `@set:PropertyName` nos DTOs de `data/firestore/`.
- Campos novos só podem ser **acrescentados** (nunca renomear nem remover) e têm de aparecer no plano marcados como "campo novo — validar com a equipa web".
- **Enums** em minúsculas `snake_case` no Firestore (D-07); o domínio usa `enum class` com `firestoreValue` e `fromFirestore(...)`. Valores desconhecidos não podem rebentar a app.
- Timestamps de auditoria (`created_at`, `updated_at`) com `FieldValue.serverTimestamp()`.
- **Telemetria (D-22):** `pool_telemetry` é só de leitura nas apps; é escrita pelo simulador (e, mais tarde, pelos sensores). Valores com mais de 30 minutos são mostrados como desatualizados.

## 5. Restrições que não mudam

1. **Stack fechada** (versões em `gradle/libs.versions.toml`): Kotlin, Jetpack Compose com Material 3, Navigation Compose, ViewModel + `StateFlow`, Hilt (KSP), coroutines, Firebase BoM (Auth, Firestore). JDK 21. Qualquer dependência nova tem de ser justificada antes.
2. **Quotas gratuitas do Firebase** e **sem Cloud Functions** (D-14):
   - consultas sempre filtradas pelo cliente com sessão iniciada e com `limit` quando a lista cresce;
   - `addSnapshotListener` só com `callbackFlow` + `awaitClose { registration.remove() }`.
3. **Datas:** fuso `Europe/Lisbon` e formatação PT-PT, sempre através de `core/time/LisbonTime.kt`.
4. **Idioma:** código 100% em inglês. Comentários em PT-PT a explicar regras de negócio e validações. Interface em PT-PT, com textos em `res/values/strings.xml` (nunca strings soltas nos `@Composable`) e acessível (`contentDescription`, alvos de toque ≥ 48 dp, contraste adequado). Linguagem simples: o cliente não é técnico.
5. **Segurança e contas:**
   - Nunca pedir para colar chaves, tokens ou passwords no chat. O `google-services.json` e o `local.properties` não vão para o Git.
   - Só entram contas com `role` `client` e `is_active: true`. O perfil vem de `users/{uid}.role`, nunca de Custom Claims (D-18).
   - As contas de clientes são criadas pela própria App Cliente (D-08); o cliente só vê os dados das suas piscinas.
   - Nunca publicar regras do Firestore (D-13); as regras novas que a app precise entram no plano do módulo.
6. **Notificações:** só **locais** (D-17), sem FCM.
7. **Identidade visual:** cores da D-03 em `ui/theme/Color.kt` (primária `#0B4F6C`, primária escura `#083B51`, fundo `#F4F7F9`); usar `MaterialTheme.colorScheme`, nunca cores soltas nos ecrãs.

## 6. Arquitetura em camadas

Fluxo unidirecional obrigatório: `ui (Composable)` → `ViewModel` → `Repository (interface no domain)` → `data (implementação)` → Firebase.

- **`domain/`**: Kotlin puro (sem Android nem Firebase). Modelos, enums, interfaces dos repositórios e regras de negócio puras (validações, cálculos).
- **`data/`**: única camada (com `core/di/`) que importa `com.google.firebase`. DTOs, mapeamento DTO ↔ domínio e implementações dos repositórios. Devolve `Result<T>` ou `Flow<T>`, nunca tipos do Firebase.
- **`core/di/`**: módulos Hilt que ligam interfaces a implementações e fornecem as instâncias do Firebase.
- **`ui/<feature>/`**: `XxxScreen.kt` (Composable sem estado: recebe `uiState` e callbacks), `XxxViewModel.kt` (`@HiltViewModel`, expõe `StateFlow<XxxUiState>`) e `XxxUiState.kt` (`data class` imutável). Proibido importar `data/` ou `com.google.firebase` na UI.
  - Estado atualizado com `_uiState.update { it.copy(...) }`; listas imutáveis.
  - Formulários: validação no ViewModel com mensagens PT-PT; em caso de falha, os dados preenchidos não se perdem; botão desativado enquanto submete.
- `scripts/check-layers.sh` falha se houver imports do Firebase fora de `data/` e `core/di/`, imports de `data/` na `ui/`, ou Android/Firebase no `domain/`.

## 7. Modo de trabalho: Planear → Aprovar → Executar → Provar

1. **Planear (sem escrever código):** ler os requisitos, o modelo de dados e o código existente; confirmar o branch; apresentar um plano curto (ficheiros por camada, coleções e campos, consultas e regras de segurança, dúvidas com proposta). **Parar e esperar aprovação.**
2. **Executar:** só o módulo aprovado.
3. **Provar (nunca dizer apenas "funciona"):** correr `bash scripts/check-layers.sh` e `./gradlew lint testDebugUnitTest assembleDebug` (no Windows: `.\gradlew.bat …`) e mostrar o resultado real.
4. **Guia de teste:** passos concretos no emulador ou no telemóvel e o que confirmar na consola do Firestore.
5. **Entregar:** só depois da prova e com confirmação explícita em cada passo.
   - **Módulo:** commit → push do `feat/*` → PR para `grupo-<a|b>` → merge (squash) com CI verde e pelo menos uma aprovação de alguém que não seja o autor.
   - **Promoção:** PR `grupo-<a|b>` → `main` (merge commit) com CI verde.
   - **Exceção (D-15):** os PR do product owner (`ldcc9298-arch`) não precisam de aprovação de outra pessoa; continuam a exigir CI verde e ausência de conflitos.

## 8. Definição de "feito" (cada módulo/PR)

- Branch `feat/<a|b>-*` criado a partir do grupo atualizado; CI verde no PR.
- Camadas respeitadas (`scripts/check-layers.sh` sem erros).
- Coleções e campos conforme `docs/modelo-dados.md`; campos novos listados na descrição do PR.
- Código em inglês, comentários e UI em PT-PT, tema Guimágua.
- Lint sem erros e sem avisos novos nos ficheiros tocados; testes unitários para a lógica pura.
- Fluxo principal testado num dispositivo ou emulador contra o Firebase real.
- Sem `google-services.json`, `local.properties`, `.idea/` nem alterações não autorizadas a ficheiros partilhados no diff.
