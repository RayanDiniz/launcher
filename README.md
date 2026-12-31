<p align="center">
  <img src="design/icones/inicio-1024.png" alt="Ícone do Início" width="128">
</p>

<h1 align="center">Início</h1>

<p align="center">
  Tela inicial (launcher) da <b>ZinidTech</b> para celular, smart TV e TV box.<br>
  Deixa os apps organizados por categoria e em pastas, com favoritos e busca. Leve, sem anúncios e sem coletar dados.
</p>

<p align="center">
  <a href="https://github.com/RayanDiniz/launcher/releases/download/teste-atual/Inicio-Android-teste.apk"><img src="https://img.shields.io/badge/Celular-baixar%20APK-101114?style=flat-square&logo=android&logoColor=3DDC84" alt="Celular"></a>
  <a href="https://github.com/RayanDiniz/launcher/releases/download/teste-atual/Inicio-TV-teste.apk"><img src="https://img.shields.io/badge/TV%20e%20TV%20box-baixar%20APK-e32636?style=flat-square&logo=androidtv&logoColor=white" alt="TV"></a>
</p>

<p align="center">
  <img src="design/capturas/celular-inicio.png" alt="Tela inicial no celular" width="220">
  <img src="design/capturas/celular-apps.png" alt="Lista de apps com categorias" width="220">
</p>
<p align="center">
  <img src="design/capturas/tv-inicio.png" alt="Início na TV" width="560">
</p>

## Baixar

| Aparelho | Download |
|---|---|
| 📱 Celular e tablet Android | [APK de teste mais novo](https://github.com/RayanDiniz/launcher/releases/download/teste-atual/Inicio-Android-teste.apk) |
| 📺 Smart TV e TV box (Android TV) | [APK de teste mais novo](https://github.com/RayanDiniz/launcher/releases/download/teste-atual/Inicio-TV-teste.apk) |

Os APKs são sempre o teste mais novo da `main` (trocados a cada mudança, sem precisar lançar versão).
As versões oficiais ficam em **[Releases → Latest](https://github.com/RayanDiniz/launcher/releases/latest)**; veja [docs/VERSOES.md](docs/VERSOES.md).

No aparelho, permita instalar apps desta fonte quando ele pedir. Na TV, o jeito mais fácil é baixar o APK pelo app
Downloader ou passar por pendrive. Só existe versão Android, porque tela inicial é coisa do Android.

### Usar como tela inicial

- **Celular:** abra o Início e vá em Ajustes > Escolher a tela inicial, ou aperte o botão de início do celular e escolha Início.
- **TV box e TVs com Android TV comum:** aperte o botão Início do controle e escolha Início (ou use Ajustes > Escolher a tela inicial).
- **TVs com Google TV:** o sistema não deixa trocar a tela inicial sem comando adb. O Início abre normalmente pela lista de apps.

## Recursos

**Celular**
- Tela inicial com relógio, data e seus apps favoritos. Toque no relógio para abrir os alarmes.
- **Papel de parede:** o do seu aparelho (um pouco escurecido para os nomes continuarem legíveis) ou um dos 3 da ZinidTech: Grade, Brilho e Linhas.
- **Aparência:** segure num lugar vazio da tela inicial (ou vá em Ajustes > Aparência) para escolher o papel de parede, o tamanho dos ícones (pequeno, médio ou grande), as colunas (4, 5, 6 ou automático), o relógio (grande, pequeno ou escondido) e se a data aparece.
- **Arrastar favoritos:** segure um favorito e arraste para mudar a ordem. Segure e solte no mesmo lugar para ver as opções.
- Deslize para cima (ou toque em ▦) para ver todos os apps, com busca sem ligar para acento: "camera" acha "Câmera".
- Categorias automáticas: Comunicação, Social, Internet, Fotos e câmera, Vídeo, Música e áudio, Jogos, Mapas e transporte, Notícias, Produtividade, Ferramentas e Outros.
- Pastas suas: toque em **+ Pasta** ou segure um app e escolha Mover para pasta. Segure a pasta para renomear ou apagar.
- Segure um app para Favoritar, mudar a ordem dos favoritos, Esconder, ver as Informações ou Desinstalar.
- Esconder e apagar pasta têm **Desfazer**. Os escondidos voltam em Ajustes > Apps escondidos.

**TV**
- Linha de favoritos e grade grande com todos os apps, feitas para o controle remoto. O card com foco ganha borda vermelha.
- Papel de parede da ZinidTech (Grade, Brilho, Linhas ou liso), em Ajustes > Aparência.
- Mostra o banner de TV de cada app; quem não tem banner aparece com o ícone e o nome.
- Segure OK (ou aperte Menu) num app para Favoritar, mudar a ordem, Esconder, ver as Informações ou Desinstalar.

**Nos dois**
- Tema escuro com o vermelho da ZinidTech e a letra Inter.
- Leve: nenhuma biblioteca extra, nenhum serviço rodando em segundo plano, ícones guardados na memória para voltar na hora.
- Exportar e Importar os ajustes (inclusive a aparência) num arquivo `.json`, para levar para outro aparelho.
- Sem internet, sem anúncios, sem conta e sem coleta de dados. A lista de apps e os ajustes ficam só no aparelho.

## Estrutura

```
android/        o app em Kotlin, sem bibliotecas extras
  app/src/main      o que é comum: lista de apps, organização, ajustes, menus, tema
  app/src/celular   a tela do celular (InicioActivity)
  app/src/tv        a tela da TV (TvActivity) e o banner
  app/src/test      testes da organização, da busca e dos ajustes
design/icones/  ícone do Início e o gerador de todos os tamanhos
play-store/     textos e imagens da página da Play Store
scripts/        fotos da tela no emulador (usado pelo workflow)
docs/           documentação
```

Por que Kotlin e não Capacitor como os outros apps do pacote: uma tela inicial precisa listar e abrir os apps instalados,
ser a tela de início do sistema e andar com o controle da TV. Feita em Kotlin puro, ela abre rápido e gasta pouca memória.
Mais detalhes em [docs/ESTRUTURA.md](docs/ESTRUTURA.md).

## Desenvolvimento

```bash
cd android
./gradlew testCelularDebugUnitTest          # testes
./gradlew assembleCelularDebug assembleTvDebug   # APKs em app/build/outputs/apk/
```

Precisa do JDK 17 ou mais novo e do Android SDK. Os ícones saem de `python3 design/icones/gerar-icones.py` (precisa do Pillow).

---

Feito pela [ZinidTech](https://zinidtech.com.br). A fonte Inter vai junto com o app, com a licença SIL Open Font License
(`android/app/src/main/assets/fontes/OFL.txt`).
