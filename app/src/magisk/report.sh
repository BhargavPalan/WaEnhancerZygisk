#!/system/bin/sh
# Creates a shareable diagnostic report in /data/local/tmp.
# Run: su -c sh /data/adb/modules/com.wmods.wppenhacer/report.sh
MODDIR="${0%/*}"
OUT="/data/local/tmp/WaEnhancer-report-$(date '+%Y%m%d-%H%M%S').txt"

package_version() {
  dumpsys package "$1" 2>/dev/null | sed -n 's/.*versionName=\([^ ]*\).*/\1/p' | head -n 1
}

{
  echo "WaEnhancer diagnostic report"
  echo "Generated: $(date '+%Y-%m-%d %H:%M:%S')"
  echo
  echo "== Device =="
  echo "Model   : $(getprop ro.product.manufacturer) $(getprop ro.product.model)"
  echo "Device  : $(getprop ro.product.device) / $(getprop ro.product.name)"
  echo "Android : $(getprop ro.build.version.release) (API $(getprop ro.build.version.sdk))"
  echo "Build   : $(getprop ro.build.display.id)"
  echo "MIUI    : $(getprop ro.miui.ui.version.name) $(getprop ro.mi.os.version.name)"
  echo "Kernel  : $(uname -a 2>/dev/null)"
  echo "SELinux : $(getenforce 2>/dev/null)"
  echo
  echo "== Root / Zygisk =="
  echo "Magisk      : $(magisk -V 2>/dev/null || echo not found)"
  echo "KernelSU dir: $([ -d /data/adb/ksu ] && echo present || echo absent)"
  echo "APatch dir  : $([ -d /data/adb/ap ] && echo present || echo absent)"
  for id in zygisksu zygisknext rezygisk brezygisk shirokozygisk onyxzygisk; do
    if [ -d "/data/adb/modules/$id" ]; then
      if [ -f "/data/adb/modules/$id/disable" ]; then
        echo "Module $id: present, disabled"
      else
        echo "Module $id: present, enabled"
      fi
    fi
  done
  echo
  echo "== Module state =="
  cat "$MODDIR/module.prop" 2>/dev/null
  if [ -f "$MODDIR/.wae_safe" ] || [ -f "$MODDIR/disable" ]; then
    echo "State: SAFE MODE (module disabled to protect boot)"
  else
    echo "State: active"
  fi
  [ -f "$MODDIR/.wae_boot_count" ] && echo "Boot attempts: $(cat "$MODDIR/.wae_boot_count" 2>/dev/null)"
  [ -f "$MODDIR/.wae_framework_restarts" ] && echo "System restarts: $(cat "$MODDIR/.wae_framework_restarts" 2>/dev/null)"
  if [ -f "$MODDIR/.wae_guard.log" ]; then
    echo "Boot guard log:"
    tail -n 40 "$MODDIR/.wae_guard.log"
  fi
  echo
  echo "== App versions =="
  for pkg in com.whatsapp com.whatsapp.w4b com.wmods.wppenhacer com.wmods.wppenhacer.w4b; do
    ver="$(package_version "$pkg")"
    [ -n "$ver" ] && echo "$pkg: $ver"
  done
  echo
  echo "== WaEnhancer module log =="
  if [ -f "$MODDIR/wae.log" ]; then
    tail -n 500 "$MODDIR/wae.log"
    if [ -f "$MODDIR/wae.old.log" ]; then
      echo "-- previous log --"
      tail -n 100 "$MODDIR/wae.old.log"
    fi
  else
    echo "(wae.log not created yet)"
  fi
  echo
  echo "== WaEnhancer logcat =="
  logcat -d -v threadtime -s WaEnhancer:V 2>/dev/null | tail -n 200
  [ -z "$(logcat -d -v threadtime -s WaEnhancer:V 2>/dev/null | tail -n 1)" ] && echo "(no WaEnhancer log entries)"
  echo
  echo "== Crash buffer =="
  logcat -d -b crash -v threadtime 2>/dev/null | tail -n 300
  echo
  echo "== Zygisk / related errors =="
  logcat -d -v threadtime 2>/dev/null | grep -iE 'WaEnhancer|ZygoteLoader|zygisk|FATAL EXCEPTION|system_server.*(FATAL|crash)|AndroidRuntime.*(com\.whatsapp|com\.wmods\.wppenhacer)' | tail -n 500
} > "$OUT" 2>&1

chmod 644 "$OUT" 2>/dev/null
echo "Report saved to: $OUT"
echo "Pull it with: adb pull $OUT"
echo "Review the file before sharing; logs may contain device or account identifiers."
