@AGENTS.md

# Específico do Claude Code

- **Pré-requisitos na máquina:**
  - JDK 21 e Android Studio (SDK da plataforma 37).
  - GitHub CLI: `winget install GitHub.cli` e depois `gh auth login`.
  - `app/google-services.json` descarregado da consola do Firebase (projeto `guimagua-app`, app Android `pt.guimagua.cliente`). Não vai para o Git.
  - O caminho do projeto não pode ter acentos (o Android Gradle Plugin recusa-o no Windows).
- **Documentação:** está no repositório do backoffice. Lê só o que o módulo precisa (`docs/modelo-dados.md`, `docs/decisoes.md` e os requisitos RF-CLI).
- **Comandos Gradle:** no Git Bash `./gradlew …`; no PowerShell `.\gradlew.bat …`.
- Fora das skills, não faças `git commit`, `git push`, `gh pr merge` nem acrescentes dependências sem aprovação explícita na conversa.
