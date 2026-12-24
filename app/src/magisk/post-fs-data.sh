#!/system/bin/sh
# Root-level bootloop guard. Runs during post-fs-data before the module is
# injected, so it still works when the module itself crashes during boot.
MODDIR="${0%/*}"
COUNT_FILE="$MODDIR/.wae_boot_count"
RESTART_FILE="$MODDIR/.wae_framework_restarts"
LOG_FILE="$MODDIR/.wae_guard.log"
SAFE_FLAG="$MODDIR/.wae_safe"
DISABLE_FLAG="$MODDIR/disable"

log() {
  echo "$(date '+%Y-%m-%d %H:%M:%S') $*" >> "$LOG_FILE" 2>/dev/null
}

if [ -f "$SAFE_FLAG" ]; then
  : > "$DISABLE_FLAG" 2>/dev/null
  log "safe mode active; keeping module disabled"
  exit 0
fi

rm -f "$RESTART_FILE" 2>/dev/null

count=0
if [ -f "$COUNT_FILE" ]; then
  count="$(cat "$COUNT_FILE" 2>/dev/null)"
  case "$count" in ''|*[!0-9]*) count=0 ;; esac
fi
count=$((count + 1))
echo "$count" > "$COUNT_FILE" 2>/dev/null

if [ "$count" -ge 3 ]; then
  log "boot did not complete after $count attempts; disabling module to prevent a bootloop"
  : > "$SAFE_FLAG" 2>/dev/null
  : > "$DISABLE_FLAG" 2>/dev/null
  exit 0
fi

log "boot attempt $count"
exit 0
