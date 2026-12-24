#!/usr/bin/env bash
# Instala o APK no emulador, abre o Início e salva fotos da tela em capturas/.
# Uso: bash scripts/capturas.sh celular|tv   (roda dentro do workflow, com o emulador ligado)
set -u
TELA="$1"
PACOTE="com.rayandiniz.launcher"
mkdir -p capturas

foto() { sleep "${2:-2}"; adb exec-out screencap -p > "capturas/$TELA-$1.png"; echo "foto: $TELA-$1"; }

if [ "$TELA" = "tv" ]; then
  APK="Inicio-TV-teste.apk"; ATIVIDADE="$PACOTE/.tv.TvActivity"
else
  APK="Inicio-Android-teste.apk"; ATIVIDADE="$PACOTE/.celular.InicioActivity"
fi

# Espera o sistema do emulador assentar e fecha avisos que ele mostra no começo.
sleep 20
adb shell input keyevent KEYCODE_BACK
adb install -r "$APK"
adb logcat -c
# Usa o Início como tela inicial do emulador, como você faria no aparelho.
adb shell cmd package set-home-activity "$ATIVIDADE" > "capturas/$TELA-log.txt" 2>&1 || true
adb shell am start -W -n "$ATIVIDADE" >> "capturas/$TELA-log.txt" 2>&1
# No celular o botão de início abre o Início. Na TV do emulador (Android TV), o sistema mantém a tela própria,
# então lá ele é aberto direto.
[ "$TELA" = "celular" ] && adb shell input keyevent KEYCODE_HOME
foto 1-inicio 5

if [ "$TELA" = "tv" ]; then
  adb shell input keyevent KEYCODE_DPAD_DOWN; foto 2-grade
  adb shell input keyevent KEYCODE_DPAD_RIGHT; foto 3-foco
  adb shell input keyevent KEYCODE_MENU; foto 4-opcoes
  adb shell input keyevent KEYCODE_DPAD_CENTER; foto 5-favoritado 3
  adb shell input keyevent KEYCODE_BACK
else
  # Desliza para cima: abre a lista de apps.
  adb shell input swipe 540 1900 540 700 120; foto 2-apps
  # Segura o primeiro app: menu de opções. Toca em Favoritar.
  adb shell input swipe 160 760 160 760 1200; foto 3-opcoes
  adb shell input keyevent KEYCODE_DPAD_DOWN; adb shell input keyevent KEYCODE_ENTER; foto 4-depois 2
  # Busca
  adb shell input keyevent KEYCODE_HOME; sleep 2
  adb shell input swipe 540 1900 540 700 120; sleep 2
  adb shell input tap 540 330; adb shell input text "con"; foto 5-busca
  adb shell input keyevent KEYCODE_HOME; foto 6-inicio-favorito

  # Versão 2: favoritos cheios, papel de parede da ZinidTech e arrastar.
  adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER \
    | tr -d '\r' | grep "/" > /tmp/componentes.txt || true
  adb exec-out run-as "$PACOTE" cat shared_prefs/inicio.xml > /tmp/prefs.xml 2>/dev/null || true
  for fundo in grade brilho linhas sistema; do
    python3 scripts/ajustes-teste.py /tmp/prefs.xml /tmp/componentes.txt "$fundo" /tmp/novo.xml >> "capturas/$TELA-log.txt"
    adb shell am force-stop "$PACOTE"
    adb shell "run-as $PACOTE sh -c 'cat > shared_prefs/inicio.xml'" < /tmp/novo.xml
    adb shell input keyevent KEYCODE_HOME
    foto "7-fundo-$fundo" 4
  done
  # Arrasta o primeiro favorito para o terceiro lugar.
  adb shell input draganddrop 160 800 760 800 1500 || true
  foto 8-arrastado 3
  # Segurar num lugar vazio abre a aparência.
  adb shell input swipe 540 1500 540 1500 1200; foto 9-aparencia 2
fi

adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" >> "capturas/$TELA-log.txt" 2>&1 || true
adb logcat -d | grep -E "AndroidRuntime|FATAL|rayandiniz|ActivityTaskManager" | tail -120 >> "capturas/$TELA-log.txt" || true
ls -la capturas
