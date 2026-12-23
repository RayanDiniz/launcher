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

adb install -r "$APK"
adb shell am start -W -n "$ATIVIDADE"
foto 1-inicio 4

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
fi

adb logcat -d | grep -E "AndroidRuntime|FATAL|com.rayandiniz" | tail -80 > "capturas/$TELA-log.txt" || true
ls -la capturas
