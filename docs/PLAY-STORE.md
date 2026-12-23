# Play Store

O Início vai numa página só da Play Store, com dois arquivos: o do celular e o da TV.

## Secrets da chave de envio

Os mesmos quatro secrets dos outros apps do pacote, em **Settings → Secrets and variables → Actions**:
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
A chave nunca fica no repositório.

## Gerar os arquivos

**Actions → AAB para a Play Store → Run workflow** gera `inicio-celular-N.aab` e `inicio-tv-N.aab` no artefato da execução.

## No Play Console

- Envie os dois AABs na mesma versão (o da TV tem o número terminando em 1).
- Em **Configuração avançada → Formatos**, adicione **Android TV** para a TV aceitar o app. O Google revisa apps de TV à parte.
- Imagens: ícone `play-store/icone-512.png`, banner de TV `play-store/banner-tv-1280x720.png`. As capturas saem do artefato `capturas-*` do workflow de APK.
- Política de privacidade: a página única dos apps da ZinidTech.

## Cuidados com a política da Play Store

- O app usa `<queries>` só para apps com ícone na tela de apps; não pede acesso a todos os pacotes (`QUERY_ALL_PACKAGES`).
- `REQUEST_DELETE_PACKAGES` só abre a tela do sistema que pergunta se você quer desinstalar; o app não desinstala nada sozinho.
- Não prometa na descrição que o app acelera o celular: ele deixa a tela inicial leve, o resto do aparelho continua igual.
