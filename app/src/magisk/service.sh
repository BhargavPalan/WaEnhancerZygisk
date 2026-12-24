#!/system/bin/sh
# Clears the boot-attempt counter once Android has finished booting, watches
# for repeated system_server restarts during the same boot, and keeps a
# persistent copy of WaEnhancer logs because some ROMs have tiny log buffers.
MODDIR="${0%/*}"
COUNT_FILE="$MODDIR/.wae_boot_count"
RESTART_FILE="$MODDIR/.wae_framework_restarts"
LOG_FILE="$MODDIR/.wae_guard.log"
SAFE_FLAG="$MODDIR/.wae_safe"
DISABLE_FLAG="$MODDIR/disable"
MODULE_LOG="$MODDIR/wae.log"
PREV_LOG="$MODDIR/wae.old.log"
LOG_PID_FILE="$MODDIR/.wae_logcat.pid"

log() {
  echo "$(date '+%Y-%m-%d %H:%M:%S') $*" >> "$LOG_FILE" 2>/dev/null
}

(
  i=0
  last_pid=""
  restarts=0
  while [ "$i" -lt 360 ]; do
    if [ "$(getprop sys.boot_completed 2>/dev/null)" = "1" ]; then
      if [ -f "$COUNT_FILE" ]; then
        count="$(cat "$COUNT_FILE" 2>/dev/null)"
        log "boot completed after attempt ${count:-1}"
        rm -f "$COUNT_FILE"
      fi
      rm -f "$RESTART_FILE"
      exit 0
    fi

    pid="$(pidof system_server 2>/dev/null | tr ' ' '\n' | head -n 1)"
    if [ -n "$pid" ]; then
      if [ -n "$last_pid" ] && [ "$pid" != "$last_pid" ]; then
        restarts=$((restarts + 1))
        echo "$restarts" > "$RESTART_FILE" 2>/dev/null
        log "system_server restarted during boot (restart $restarts)"
        if [ "$restarts" -ge 3 ]; then
          log "system_server crash loop detected; disabling module to prevent a bootloop"
          : > "$SAFE_FLAG" 2>/dev/null
          : > "$DISABLE_FLAG" 2>/dev/null
          exit 0
        fi
      fi
      last_pid="$pid"
    fi

    sleep 5
    i=$((i + 1))
  done
) >/dev/null 2>&1 &

running=0
if [ -f "$LOG_PID_FILE" ]; then
  oldpid="$(cat "$LOG_PID_FILE" 2>/dev/null)"
  if [ -n "$oldpid" ] && kill -0 "$oldpid" 2>/dev/null; then
    running=1
  fi
fi

if [ "$running" = "0" ]; then
  size=0
  if [ -f "$MODULE_LOG" ]; then
    size="$(wc -c < "$MODULE_LOG" 2>/dev/null | tr -d ' ')"
  fi
  case "$size" in ''|*[!0-9]*) size=0 ;; esac
  if [ "$size" -gt 524288 ]; then
    mv -f "$MODULE_LOG" "$PREV_LOG" 2>/dev/null
  fi
  (
    while true; do
      logcat -v threadtime -s WaEnhancer:V >> "$MODULE_LOG" 2>/dev/null
      sleep 2
    done
  ) >/dev/null 2>&1 &
  echo "$!" > "$LOG_PID_FILE" 2>/dev/null
fi
