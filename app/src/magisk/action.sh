#!/system/bin/sh
# Module Action button: prints health and recent logs. Read-only.
MODDIR="${0%/*}"
VERSION="$(sed -n 's/^version=//p' "$MODDIR/module.prop" 2>/dev/null | head -n 1)"

echo "WaEnhancer status"
echo "-----------------"
echo "Version   : ${VERSION:-unknown}"

if [ -f "$MODDIR/.wae_safe" ] || [ -f "$MODDIR/disable" ]; then
  echo "State     : SAFE MODE (module disabled to protect your boot)"
  echo "Recover   : reflash the module ZIP, or delete disable, .wae_safe,"
  echo "            .wae_boot_count and .wae_framework_restarts from $MODDIR and reboot"
else
  echo "State     : active"
fi

[ -f "$MODDIR/.wae_boot_count" ] && echo "Boot tries: $(cat "$MODDIR/.wae_boot_count" 2>/dev/null)"
[ -f "$MODDIR/.wae_framework_restarts" ] && echo "System restarts: $(cat "$MODDIR/.wae_framework_restarts" 2>/dev/null)"

if [ -f "$MODDIR/.wae_guard.log" ]; then
  echo
  echo "Boot guard log:"
  tail -n 8 "$MODDIR/.wae_guard.log"
fi

echo
echo "Diagnostic report:"
echo "  su -c sh $MODDIR/report.sh"
echo
echo "Recent module log:"
if [ -f "$MODDIR/wae.log" ]; then
  tail -n 12 "$MODDIR/wae.log"
else
  logcat -d -s WaEnhancer:V 2>/dev/null | tail -n 12
  [ -z "$(logcat -d -s WaEnhancer:V 2>/dev/null | tail -n 1)" ] && echo "(no persistent log yet - reproduce the issue and try again)"
fi
