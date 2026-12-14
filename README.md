# guimagua-app-cliente

App Android dos clientes da Guimágua: conta ligada à ficha do cliente, estado da água em tempo real com alertas, próxima visita, pedidos à Guimágua (avaria, orçamento, visita técnica) e relatórios das visitas em PDF.

As regras de engenharia estão no [`AGENTS.md`](AGENTS.md); a documentação do projeto está no repositório [`guimagua-web-backoffice`](https://github.com/AM2026-2027/guimagua-web-backoffice) (pasta `docs/`). Desta app: [`docs/05-app-cliente/`](https://github.com/AM2026-2027/guimagua-web-backoffice/tree/main/docs/05-app-cliente) (ecrãs, regras, dados, testes), o [manual do cliente](https://github.com/AM2026-2027/guimagua-web-backoffice/blob/main/docs/10-manuais/cliente.md) e o [guião do teste final](https://github.com/AM2026-2027/guimagua-web-backoffice/blob/main/docs/09-testes/teste-final.md).

## Arrancar

1. JDK 21 e Android Studio (SDK da plataforma 37).
2. Clonar para um caminho **sem acentos** (o Android Gradle Plugin recusa-o no Windows), por exemplo `C:\dev\guimagua-app-cliente`.
3. Descarregar o `google-services.json` da consola do Firebase (projeto `guimagua-app`, app Android `pt.guimagua.cliente`) para `app/`. Não vai para o Git.
4. `./gradlew assembleDebug` (no PowerShell: `.\gradlew.bat assembleDebug`).
