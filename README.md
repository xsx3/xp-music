# XP Music

**Descubra seu próximo som com inteligência artificial.**

XP Music é um aplicativo Android do Estúdio XPSky para descobrir músicas e playlists por gênero, humor, atividade ou descrição livre. O app consulta o backend XP Sky, que utiliza Gemini para interpretar a busca e APIs oficiais para localizar resultados no Spotify e YouTube.

## Recursos

- Pesquisa em português e descrições livres.
- Sugestões de músicas e playlists, com perfil de preferências local e favoritos.
- Prévia pelos players oficiais do Spotify e YouTube, quando disponível.
- Abertura da música ou playlist no serviço original.
- Login com Google, sessão criptografada e opção de sair da conta.
- Sem anúncios, sem assinatura de pagamento, sem download ou retransmissão de músicas.

## Instalação

Android 8.0 (API 26) ou superior. Baixe o APK na área [Releases](https://github.com/xsx3/xp-music/releases). O aplicativo depende do serviço XP Sky em https://api.xpsky.online e das cotas e disponibilidade dos provedores. A disponibilidade do login depende da configuração Google OAuth do serviço. Não é um serviço de streaming e não é afiliado ao Google, Spotify ou YouTube.

## Desenvolvimento

O cliente nativo usa Java, Android SDK 35 e JDK 17. Com Gradle 8.9 e o SDK instalado:

```bash
gradle :app:assembleDebug
```

O script `build.sh` também compila diretamente com o Android SDK e JDK. Configure `ANDROID_HOME` e `JAVA_HOME`. Para atualização assinada, mantenha a mesma chave de distribuição em ambiente privado; nunca envie uma chave de assinatura ao repositório.

## Privacidade e arquitetura

O aplicativo não inclui credenciais do Gemini, Spotify ou YouTube. As chaves dos provedores permanecem no servidor. A autenticação Google ocorre no navegador oficial; a aplicação recebe somente o token opaco de sessão do XP Music por HTTPS. O servidor bloqueia buscas anônimas. Preferências de gênero e favoritos são salvos no dispositivo; preferências selecionadas e o texto da pesquisa são enviados à API para gerar sugestões. Os resultados de catálogo não alimentam o modelo de IA.

Os players incorporados são fornecidos pelos próprios serviços, respeitando disponibilidade de reprodução. Não há extração de áudio. A API e os serviços de terceiros têm limites de uso; acesso comercial e distribuição em larga escala dependem das permissões dos provedores.

## Versão 0.3.2

Login Google validado em aparelho real, retorno ao app, validação de sessão e busca de músicas e playlists via servidor.

Desenvolvido por [Estúdio XPSky](https://studio.xpsky.online/).

## Licenca
O codigo-fonte do cliente Android XP Music (Estudio XPSky) e licenciado sob GPL-3.0-only. O backend e as credenciais de provedores nao fazem parte deste repositorio.
