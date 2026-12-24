# Install the module app bundled in this variant of the ZIP.
# The ZIP flashed from the manager contains the matching APK under apk/.
ui_print "- Installing WaEnhancer app"

APK_DIR="$MODPATH/apk"
if [ ! -d "$APK_DIR" ]; then
  ui_print "! No apk/ directory found; skipping app installation"
  return 0 2>/dev/null || exit 0
fi

if ! command -v pm >/dev/null 2>&1; then
  ui_print "! Package manager not available (recovery install?)"
  ui_print "! Install the APK from $APK_DIR after booting Android"
  return 0 2>/dev/null || exit 0
fi

for apk in "$APK_DIR"/*.apk; do
  [ -f "$apk" ] || continue
  name="$(basename "$apk")"
  ui_print "  Installing $name"
  if pm install -r -g "$apk" >/dev/null 2>&1; then
    ui_print "  Installed $name"
  else
    ui_print "! Failed to install $name automatically"
    ui_print "! Install it from $apk after booting Android"
  fi
done
