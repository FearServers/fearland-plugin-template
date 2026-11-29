# Template de plugin FearLand

Ponto de partida para plugins Paper próprios da FearLand. Inclui o build Gradle, um plugin mínimo, o contrato de destinos de deploy e o caller de build por Pull Request. Não é um template para plugins Velocity.

## Criar um plugin

1. Crie o repositório `FearServers/fearland-<nome>` a partir deste template e coloque-o em `plugins/` no workspace FearLand.
2. Personalize `settings.gradle.kts`, o pacote e a classe de exemplo, `src/main/resources/plugin.yml` e `deploy-targets.json`. Os destinos devem existir em `fearland-server/servers/` ou estar declarados como adiados.
3. O proprietário regista o repositório em `tools/workspace.toml` e executa `tools/fl ci sync` para configurar o caller de CI.
4. Desenvolva e valide localmente. Siga as regras comuns do workspace em `AGENTS.md`; as pontes `AGENTS.md` e `CLAUDE.md` deste template já estão preparadas para descoberta.

O build necessita dos artefactos `br.fearland:core` e `br.fearland:paper` no Maven local. A preparação do workspace publica-os.

## Desenvolvimento e integração

```bash
./gradlew build
```

O build compila e empacota o plugin; não faz deploy. O workflow de CI valida Pull Requests prontos para revisão dirigidos a `main`, exceto alterações só documentais. Para instalar em staging, usar o fluxo `fl deploy` do workspace, depois de cumprir os gates de teste e deploy. Promoção para produção segue o processo do proprietário.

Consulte [FearLand — desenvolvimento](https://github.com/FearServers/fearland/blob/dev/docs/development.md), [deploy](https://github.com/FearServers/fearland/blob/dev/docs/deployment.md) e [testes](https://github.com/FearServers/fearland/blob/dev/docs/testing.md) para os procedimentos atuais.
