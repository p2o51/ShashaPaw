# Adapted from Ember (GPL-3.0-only). Restarts Android's userspace; the kernel and a temporary root stay.
ksud=/data/adb/ksud
busybox=/data/adb/ksu/bin/busybox
[ -x "$ksud" ] && "$ksud" help soft-reboot >/dev/null 2>&1 || exit 39
# ksud skips its soft reboot with exit 0 when a late-loaded kernel module has another UAPI version.
user=$("$ksud" -V 2>/dev/null | grep -oE 'uapi:[[:space:]]*[0-9]+' | grep -oE '[0-9]+' | head -n 1)
kernel=$("$ksud" debug info 2>/dev/null | grep -oE '^uapi_version:[[:space:]]*[0-9]+' | grep -oE '[0-9]+' | head -n 1)
emulate=0
if [ -n "$user" ] && [ -n "$kernel" ] && [ "$user" != "$kernel" ]; then
    [ -x "$busybox" ] || exit 39
    emulate=1
fi
if [ "$1" = check ]; then echo "emulate=$emulate"; exit 0; fi
# KernelSU runs this file in every soft reboot of its own, so its button and other tools are covered too.
hook=/data/adb/emulated-soft-reboot.d/spectrum.sh
mkdir -p "${hook%/*}" && cat > "$hook.tmp" <<'EOF' && chmod 755 "$hook.tmp" && mv -f "$hook.tmp" "$hook" || exit 39
#!/system/bin/sh
# Written by Spectrum; safe to delete. Adapted from Ember (GPL-3.0-only).
# Vector's dex2oat wrapper would still cover the real compiler, so its next daemon would run the wrapper
# from the wrapper: the next app install then eats all memory until the kernel panics (JingMatrix/Vector#1039).
for bin in dex2oat32 dex2oatd32 dex2oat64 dex2oatd64; do
    target=/apex/com.android.art/bin/$bin
    for pid in 1 $$; do
        tries=0
        while grep -qs "zygisk_vector/bin/[^ ]* $target " "/proc/$pid/mountinfo"; do
            [ $tries -lt 8 ] || { [ "$1" = unmount ] && exit 45; break; }
            nsenter -t "$pid" -m -- umount -l "$target"
            tries=$((tries + 1))
        done
    done
done
[ "$1" = unmount ] && exit 0
# ColorOS counts every restart as a system_server crash: it drops the Play Store update, then forces a full reboot.
rm -f /metadata/boot_monitor/clear_next_boot /metadata/boot_monitor/repair_exhausted
setprop persist.sys.boot_monitor.mode normal
setprop sys.bootprotector.bootabnormal false
setprop sys.system_server.start_count 0
stop boot_monitor_service
sleep 0.2
start boot_monitor_service
# A leftover Vector daemon would crash the new one. Last, because system_server dies with it.
for pid in $(pidof vectord 2>/dev/null); do kill -9 "$pid"; done
rm -f /data/adb/lspd/.cli_sock
EOF
[ "$1" = hook ] && exit 0
[ "$1" = start ] || exit 39
sh "$hook" unmount || exit 45
# Detached, so it outlives the app and this root shell. No single quotes inside.
setsid sh -c '
sleep 1
sh /data/adb/emulated-soft-reboot.d/spectrum.sh
[ "$1" = 1 ] || exec /data/adb/ksud soft-reboot
busybox=/data/adb/ksu/bin/busybox
export ASH_STANDALONE=1 PATH=/data/adb/ksu/bin:/system/bin:/vendor/bin:$PATH
/data/adb/ksu/bin/resetprop sys.boot_completed 0 || setprop sys.boot_completed 0
each() {
    for dir in /data/adb/modules/*; do
        [ -f "$dir/$1" ] && [ ! -f "$dir/disable" ] && [ ! -f "$dir/remove" ] || continue
        if [ "$1" = service.sh ]; then $busybox sh "$dir/$1" & else $busybox sh "$dir/$1"; fi
    done
}
each emulated-soft-reboot.sh
stop
i=0
while [ $i -lt 30 ] && pidof zygote64 >/dev/null; do sleep 0.2; i=$((i + 1)); done
# Again, as nothing can report a crash any more.
sh /data/adb/emulated-soft-reboot.d/spectrum.sh
each post-fs-data.sh
start
sleep 0.2
each service.sh
for file in /data/adb/service.d/*.sh; do [ -f "$file" ] && $busybox sh "$file" & done
' _ "$emulate" </dev/null >/dev/null 2>&1 &
echo started
