# Estrutura do Início

## Por que Kotlin

Os outros apps do pacote ZinidTech são HTML e JavaScript com Capacitor. O Início é diferente porque é uma tela inicial:

- precisa listar os apps instalados e abri-los (PackageManager);
- precisa ser escolhido como tela de início do sistema (categoria HOME) e aparecer na lista de apps da TV (LEANBACK_LAUNCHER);
- na TV, tudo tem que andar com as setas do controle.

Uma página dentro de um WebView deixaria a tela inicial mais pesada, que é o contrário do que ela promete.
Por isso o app é Kotlin puro, sem nenhuma biblioteca extra (nem AndroidX): só o Android, desde o Android 5.

## Um código, dois apps

O projeto tem dois sabores (flavors) do Gradle:

| Sabor | O que tem | APK |
|---|---|---|
| `celular` | `InicioActivity`: relógio, favoritos, lista de apps com busca, categorias e pastas | `Inicio-Android-teste.apk` |
| `tv` | `TvActivity`: favoritos e grade 16:9 para o controle remoto, banner da TV | `Inicio-TV-teste.apk` |

Os dois usam o mesmo pacote `com.rayandiniz.launcher`, para ficarem na mesma página da Play Store
(o número da versão termina em 0 no celular e em 1 na TV, porque a loja não aceita dois iguais).

## Arquivos principais

| Arquivo | O que faz |
|---|---|
| `main/.../Organizacao.kt` | o modelo `App`, as categorias automáticas, a busca e a ordem alfabética (sem nada do Android, testado) |
| `main/.../Ajustes.kt` | favoritos, escondidos, pastas, recentes e aparência; imutável, para o Desfazer; salva e lê em JSON (testado) |
| `main/.../Catalogo.kt` | lista os apps, guarda os ícones na memória, abre apps, informações, desinstalar, escolher tela inicial |
| `main/.../Base.kt` | o que as duas telas têm em comum: tema, aviso com Desfazer, menus, exportar e importar |
| `main/.../Visual.kt` | os temas claro e escuro do Upaon (cores de `upaon-os/libs/libtela/src/tema.rs`) e os componentes |
| `main/.../Icones.kt` | os ícones no quadrado arredondado do Upaon e os de letra colorida |
| `main/.../Fundos.kt` | o degradê do Upaon e os papéis de parede da ZinidTech, desenhados pelo app (sem imagens) |
| `celular/.../InicioActivity.kt` | a tela do celular, no jeito da Edição Móvel do Upaon (`upaon-os/sistema/vitral/src/movel.rs`) |
| `tv/.../TvActivity.kt` | a tela da TV |

## Desempenho

- A lista de apps é montada numa linha de fundo e fica guardada enquanto o app está aberto; a tela volta na hora.
- Os ícones são desenhados uma vez no tamanho da tela e guardados em memória (até 1/8 da memória do app).
- Quando um app é instalado ou removido, o sistema avisa e a lista é refeita.
- Não há serviço em segundo plano nem acesso à internet (o app nem pede essa permissão).
