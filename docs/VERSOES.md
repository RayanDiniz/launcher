# Versões e downloads

## APKs de teste

Cada push na `main` gera os dois APKs de debug e os coloca na pré-release fixa `teste-atual`, que o README usa:

- Celular: `https://github.com/RayanDiniz/launcher/releases/download/teste-atual/Inicio-Android-teste.apk`
- TV: `https://github.com/RayanDiniz/launcher/releases/download/teste-atual/Inicio-TV-teste.apk`

Também fica uma pré-release `teste-N` com o histórico. Numa pull request, os APKs vão para a pré-release `teste-pr-<número>`,
para testar antes do merge.

O mesmo workflow abre os dois APKs num emulador (celular e TV) e guarda fotos da tela no artefato `capturas-celular` e `capturas-tv`.

## Versão oficial

1. Faça o merge das mudanças na `main`.
2. Abra **Actions → Versão oficial (downloads) → Run workflow** e digite o número (por exemplo `1.0.0`).
3. O workflow roda os testes, gera `Inicio-Android.apk` e `Inicio-TV.apk` e cria a versão `v1.0.0` em Releases, marcada como Latest.

Com os secrets da chave de envio cadastrados (veja `PLAY-STORE.md`), os APKs saem assinados como release; sem eles, saem de debug.

Observação: os APKs de debug são assinados com uma chave diferente a cada execução. Se o Android disser que não dá para atualizar,
desinstale o Início antes de instalar o novo. Seus ajustes podem ser levados com Ajustes > Exportar ajustes.
