#!/usr/bin/env bash
# Instalador en 1 paso para EngineX Remote Pro (Mod Prime 4 + APK Android).
# Uso:
#   ./install_on_prime4_and_phone.sh [IP_PRIME4] [CODIGO_ACCESO]
# Ejemplo:
#   ./install_on_prime4_and_phone.sh 192.168.0.15 Z2M5-PNQQ
set -euo pipefail

DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
IP="${1:-192.168.0.15}"
CODE="${2:-Z2M5-PNQQ}"
MOD_TGZ="$DIR/dist/enginex-remote-pro-1.3.0.tar.gz"
APK_FILE="$DIR/dist/EngineX-Remote-v4.0.0.apk"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

echo "=== 1/4 · Autenticando con Prime 4 en http://$IP:8080 ==="
HTTP_CODE=$(curl -sS -o /dev/null -w "%{http_code}" -c "$COOKIE_JAR" \
  -X POST --data-urlencode "token=$CODE" "http://$IP:8080/login")
if [ "$HTTP_CODE" != "303" ] && [ "$HTTP_CODE" != "200" ]; then
  echo "ERROR: No se pudo iniciar sesión en http://$IP:8080 (HTTP $HTTP_CODE)." >&2
  echo "Comprueba que la Prime 4 está encendida y el código '$CODE' es correcto." >&2
  exit 1
fi
echo "OK: Sesión iniciada."

echo "=== 2/4 · Subiendo y activando Mod enginex-remote-pro en Mod Hub ==="
curl -sS -b "$COOKIE_JAR" -X POST \
  -H "Content-Type: application/json" \
  -d '{"id":"enginex-remote-pro","action":"uninstall"}' \
  "http://$IP:8080/api/mods" >/dev/null 2>&1 || true
curl -fsS -b "$COOKIE_JAR" -X POST \
  -F "file=@$MOD_TGZ" \
  "http://$IP:8080/api/mods/upload" >/dev/null
curl -fsS -b "$COOKIE_JAR" -X POST \
  -H "Content-Type: application/json" \
  -d '{"id":"enginex-remote-pro","enabled":true}' \
  "http://$IP:8080/api/mods" >/dev/null

sleep 2
if curl -fsS "http://$IP:17910/health" >/dev/null 2>&1; then
  echo "OK: Demonio enginex-remoted respondiendo en http://$IP:17910"
else
  echo "AVISO: Mod subido y activado; reinicia Engine para cargar RemoteBridge.qml."
fi

echo "=== 3/4 · Reiniciando interfaz Engine para cargar RemoteBridge.qml ==="
curl -sS -b "$COOKIE_JAR" -X POST "http://$IP:8080/api/ui?restart=1" >/dev/null || true

echo "=== 4/4 · Instalando / copiando APK en móvil Android conectado ==="
if command -v adb >/dev/null 2>&1 && adb devices | awk 'NR>1 && $2=="device"{found=1} END{exit !found}'; then
  if adb install -r "$APK_FILE"; then
    echo "OK: EngineX Remote instalada directamente en el móvil."
  else
    echo "AVISO: adb install bloqueado por permisos MIUI/HyperOS; copiando a /sdcard/Download/..."
    adb push "$APK_FILE" /sdcard/Download/EngineX-Remote-v4.0.0.apk
    echo "OK: Abre Archivos → Descargas → EngineX-Remote-v4.0.0.apk para instalar."
  fi
else
  echo "No hay móvil conectado por ADB. Si ya la copiaste antes, la tienes en /sdcard/Download/EngineX-Remote-v4.0.0.apk"
fi

echo ""
echo "¡Listo! Espera ~10s a que termine de recargar la pantalla de la Prime 4 y abre 'EngineX Remote' en tu móvil."
