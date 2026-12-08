# AGENTS.md — Regras, Arquitetura e Manual do Agente (Guimágua)

Este documento define o contexto, as regras de negócio, a arquitetura, o modelo de dados e as convenções oficiais do projeto Guimágua.

---

## 1. Contexto do Produto

- **Guimágua:** Empresa de construção, remodelação e manutenção de piscinas.
- **Ecossistema:**
  - **Backoffice Web:** Gestão interna (acesso exclusivo a utilizadores com role `admin`).
  - **App Cliente & App Guimágua (Técnico/Comercial):** Aplicações móveis Android em Kotlin (Jetpack Compose).
  - **Firebase Partilhado:** Todos os componentes partilham o mesmo projeto Firebase (`Auth` + `Cloud Firestore` + `Storage`).
- **Precedência de Documentação:**
  `AGENTS.md` > `docs/decisoes.md` > `docs/modelo-dados.md` > specs/protótipos Trello.
  *(Decisões oficiais sobrepõem-se a protótipos ou especificações anteriores se houver contradição).*

---

## 2. Modelo de Dados Oficial (Firestore)

A fonte da verdade é [`docs/modelo-dados.md`](file:///C:/Projects/Escola/guimagua-app-cliente-main/guimagua-app-cliente-main/docs/modelo-dados.md).

### Nomes de Coleções (Fixo)
- `users` (doc ID: `uid`)
- `clients`
- `pools`
- `services`
- `consumables`
- `appointments`
- `tickets`
- `pool_readings`
- `settings/alert_thresholds`

*Nunca usar nomes alternativos ou em português (ex.: service_catalog, inventory, agenda_events).*

### Enums (snake_case em minúsculas)
- **`users.role`:** `admin`, `client`, `technician`, `commercial`
- **`services.type`:** `maintenance`, `repair`, `commercial_survey`
- **`appointments.status`:** `scheduled`, `in_progress`, `completed`, `cancelled`
- **`tickets.status`:** `pending`, `in_analysis`, `responded`

### Regras de Campos e Validações
- **Formato:** Nomes de campos em inglês, `snake_case`.
- **Datas:** Usar sempre `serverTimestamp()`, nunca `new Date()` no cliente.
- **Validações Físicas:**
  - pH: `6.8` a `8.2`
  - Cloro: `0.5` a `3.0` ppm
  - Temperatura: `0` a `45` °C
  - Volume de piscina: `> 0` m³

---

## 3. Decisões de Arquitetura em Vigor (D-01 a D-15)

- **D-01:** O Backoffice Web é exclusivamente para a equipa interna (`admin`). Não existe portal web para clientes.
- **D-02:** O modelo de dados oficial do Firestore é o da App Android.
- **D-03:** Identidade visual Guimágua: Primária `#0B4F6C`, Escura `#083B51`, Fundo `#F4F7F9`.
- **D-04:** As regras de desenvolvimento vivem neste ficheiro (`AGENTS.md`).
- **D-05:** Listas pequenas são carregadas e filtradas no cliente; listas grandes/crescentes usam paginação por cursor (`limit` + `startAfter`).
- **D-06:** Fluxo de Git: `feat/<a|b>-<modulo>` → PR para `grupo-<a|b>` → PR para `main`. CI verde obrigatório.
- **D-07:** Enums guardados em minúsculas `snake_case` no Firestore e mapeados para rótulos em PT-PT na UI.
- **D-08:** Criação de técnicos e comerciais no módulo `team` via Firebase Auth secundário (`inMemoryPersistence`) com envio de reset de password. Desativação via `is_active: false`.
- **D-09:** Ficheiros (fotos, PDFs) armazenados exclusivamente no Firebase Storage; Firestore guarda apenas os caminhos.
- **D-10:** Stock comprometido = soma dos `base_consumables` dos agendamentos `scheduled`/`in_progress`. Stock projetado = físico − comprometido.
- **D-11:** Limiares de alerta guardados em `settings/alert_thresholds`.
- **D-12:** Alerta gerado quando a última `pool_reading` fica fora dos limiares.
- **D-13:** Regras de segurança (`firestore.rules` e `storage.rules`) são partilhadas com a equipa Android e não são publicadas via Web.
- **D-14:** Plano Firebase Blaze para testes; quotas gratuitas mantidas; sem Cloud Functions.
- **D-15:** PRs do Product Owner dispensam aprovação manual (CI verde obrigatório).

---

## 4. Arquitetura em 4 Camadas

O código deve respeitar rigorosamente o fluxo em 4 camadas:
`Componentes (UI)` → `Hooks` → `Serviços` → `Firebase SDK`

1. **Serviços (`src/services/`):** Único local permitido para importar o SDK do Firebase.
2. **Hooks (`hooks/`):** Gerem estado, subscrições (`onSnapshot`) e reatividade.
3. **Utilitários (`utils/`):** Funções puras de conversão, validação e mapeamento de labels PT-PT.
4. **Componentes/Páginas (`components/`, `pages/`):** Apresentacionais; proibido importar Firebase SDK diretamente.

---

## 5. Modo de Trabalho do Agente

Ao trabalhar num módulo ou funcionalidade, o agente deve seguir o ciclo:

1. **Planear (sem alterar código):** Apresentar a estrutura de ficheiros, coleções/campos, estratégia de leitura no Firestore e dúvidas.
2. **Aprovação:** Aguardar validação antes de escrever código.
3. **Executar:** Implementar respeitando as 4 camadas e convenções.
4. **Provar:** Executar verificação de lint, build e tipos/testes.
5. **Entregar:** Registar alterações efetuadas e passos de teste.
