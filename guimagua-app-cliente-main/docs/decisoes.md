# Decisões de Arquitetura em Vigor (D-01 a D-15)

Este documento regista as decisões oficiais tomadas para o ecossistema Guimágua.

---

- **D-01:** A Web é exclusivamente o Backoffice de gestão interna (acesso só para utilizadores com role `admin`). Não existe portal web de cliente nem áreas públicas.
- **D-02:** O modelo de dados oficial é definido e mantido em alinhamento constante com as aplicações Android.
- **D-03:** A paleta de cores institucional consiste em: Primária `#0B4F6C`, Escura `#083B51`, Fundo `#F4F7F9`.
- **D-04:** As regras de conduta e desenvolvimento do projeto vivem no ficheiro `AGENTS.md`.
- **D-05:** Coleções/listas pequenas (serviços, utilizadores) são carregadas integralmente e filtradas no cliente; listas grandes/crescentes (clientes, agendamentos, consumíveis) implementam paginação por cursor (`limit` + `startAfter`).
- **D-06:** O fluxo Git segue a regra `feat/<a|b>-<modulo>` → PR para `grupo-<a|b>` → PR para `main`, exigindo integração contínua (CI) a passar com sucesso.
- **D-07:** Todos os enums são persistidos no Firestore em minúsculas `snake_case` e mapeados para etiquetas legíveis em PT-PT na camada de apresentação.
- **D-08:** Contas de técnicos e comerciais são criadas pelo admin via fluxo com Firebase Auth secundário (`inMemoryPersistence`), gerando password temporária e enviando email de reposição de password. A desativação de contas é efetuada por `is_active: false`.
- **D-09:** Ficheiros multimédia (fotografias, PDFs) são guardados estritamente no Firebase Storage. O Firestore armazena apenas os caminhos relativos/referências.
- **D-10:** O stock comprometido equivale à soma dos `base_consumables` dos agendamentos nos estados `scheduled` ou `in_progress`. O stock projetado é dado por `stock_quantity − comprometido`.
- **D-11:** Os limiares de alerta de parâmetros físico-químicos são mantidos no documento `settings/alert_thresholds`.
- **D-12:** É considerado alerta qualquer valor da última medição (`pool_readings`) que se encontre fora dos limiares configurados.
- **D-13:** As regras de segurança do Firestore (`firestore.rules`) e do Storage (`storage.rules`) são partilhadas entre a Web e o Android e não são publicadas pelo pipeline Web.
- **D-14:** O projeto utiliza o plano Blaze do Firebase para suporte a Storage durante o desenvolvimento/testes, mantendo a operação dentro das quotas gratuitas sem dependência de Cloud Functions.
- **D-15:** Os Pull Requests criados pelo Product Owner dispensam aprovação manual de revisão, mantendo todavia a obrigatoriedade da CI verde.
