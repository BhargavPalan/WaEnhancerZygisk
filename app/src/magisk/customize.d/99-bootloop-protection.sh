# Configure bootloop protection and reset its state on every install.
# Reflashing the module ZIP is the documented way to recover from safe mode.
ui_print "- Configuring bootloop protection"

for f in post-fs-data.sh service.sh action.sh report.sh; do
  [ -f "$MODPATH/$f" ] && chmod 755 "$MODPATH/$f"
done

rm -f "$MODPATH/.wae_boot_count" "$MODPATH/.wae_framework_restarts" \
      "$MODPATH/.wae_safe" "$MODPATH/.wae_guard.log" "$MODPATH/.wae_logcat.pid" \
      "$MODPATH/disable"

LIVE_DIR="/data/adb/modules/com.wmods.wppenhacer"
if [ "$MODPATH" != "$LIVE_DIR" ] && [ -d "$LIVE_DIR" ]; then
  rm -f "$LIVE_DIR/.wae_boot_count" "$LIVE_DIR/.wae_framework_restarts" \
        "$LIVE_DIR/.wae_safe" "$LIVE_DIR/.wae_guard.log" "$LIVE_DIR/.wae_logcat.pid" \
        "$LIVE_DIR/disable"
fi

ui_print "- Bootloop protection: auto-disables after 3 incomplete boots or framework crash loops"
