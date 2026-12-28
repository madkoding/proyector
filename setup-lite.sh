#!/system/bin/sh
# setup-lite.sh — solo limpieza de malware y bloatware, sin tuning de CPU/VM/ZRAM/termico.
# Uso: adb push setup-lite.sh /data/local/tmp/ && adb shell su 0 sh /data/local/tmp/setup-lite.sh
# Antes: adb install -r launcher/build/launcher.apk (opcional; ver launcher/build.sh)

mkdir -p /data/ttyunos

# Reemplaza los scripts de arranque de fabrica, que descargan y ejecutan codigo remoto.
for f in v9ying.sh custom.sh; do
  printf '#!/system/bin/sh\n# limpiado: sin descargas remotas\n' > /data/ttyunos/$f
  chmod 755 /data/ttyunos/$f
done

# pm disable-user no sobrevive al reinicio en este equipo, por eso se repite en el arranque.
cat > /data/ttyunos/ttyunos.sh << 'EOF'
#!/system/bin/sh
for pkg in \
  com.google.android.gms \
  com.android.vending \
  com.google.android.syncadapters.contacts \
  com.google.android.tvrecommendations \
  com.google.android.katniss \
  com.google.android.partnersetup \
  com.netflix.mediaclient \
  com.master.tv.market \
  com.master.apps \
  com.master.accessibility \
  com.overseas.store.appstore \
  com.android.mgstv \
  com.bozee.usbdisplay \
  com.android.chrome \
  com.mxtech.videoplayer.ad \
  com.amazon.avod.thirdpartyclient \
  com.define.shellservice \
  com.fb \
  com.koushikdutta.superuser \
  com.droidlogic.updater \
; do
  pm disable-user --user 0 $pkg 2>/dev/null
done

# El launcher de fabrica solo se desactiva si el propio esta instalado.
if pm path cl.madkoding.minilauncher >/dev/null 2>&1; then
  cmd package set-home-activity cl.madkoding.minilauncher/.Main
  pm disable-user --user 0 com.htc.htclauncherhighenglishd08
  am start -a android.intent.action.MAIN -c android.intent.category.HOME
fi

# Bloquea los servidores de la puerta trasera de fabrica (por si algo mas los usa).
sleep 20
# Los dos ultimos son de la correccion de imagen (tcorrection), que se deja activa.
for host in 123.207.77.74 apk.v8ying.com jm.v7ying.com jm.v9ying.com jm.ttyunos.com \
            appreg.clapvf.com txy.jiumaoos.com; do
  iptables -I OUTPUT -d $host -j REJECT 2>/dev/null
done

# El Bluetooth se vuelve a encender en cada arranque.
svc bluetooth disable
EOF
chmod 755 /data/ttyunos/ttyunos.sh
sh /data/ttyunos/ttyunos.sh

# Sin equipos Bluetooth vinculados (el control es infrarrojo). Para volver: svc bluetooth enable
svc bluetooth disable

settings put global window_animation_scale 0.5
settings put global transition_animation_scale 0.5
settings put global animator_duration_scale 0.5

echo "Listo. Reinicia y comprueba que arranca antes de cambiar el launcher."
