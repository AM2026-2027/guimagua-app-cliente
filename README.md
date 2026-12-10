# guimagua-app-cliente

App Android dos clientes da Guimágua: conta, piscinas e valores da água em tempo real.

As regras de engenharia estão no [`AGENTS.md`](AGENTS.md); a documentação do projeto está no repositório [`guimagua-web-backoffice`](https://github.com/AM2026-2027/guimagua-web-backoffice) (pasta `docs/`).

## Arrancar

1. JDK 21 e Android Studio (SDK da plataforma 37).
2. Clonar para um caminho **sem acentos** (o Android Gradle Plugin recusa-o no Windows), por exemplo `C:\dev\guimagua-app-cliente`.
3. Descarregar o `google-services.json` da consola do Firebase (projeto `guimagua-app`, app Android `pt.guimagua.cliente`) para `app/`. Não vai para o Git.
4. `./gradlew assembleDebug` (no PowerShell: `.\gradlew.bat assembleDebug`).
