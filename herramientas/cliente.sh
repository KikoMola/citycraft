# Abre el juego sin monitor, lo maneja y saca capturas. Uso: . herramientas/cliente.sh; abre; pon; cl 960 485; fo menu; cierra
# Una vez por contenedor: apt-get update; apt-get install -y -qq xvfb xdotool mesa-utils libgl1-mesa-dri libglx-mesa0 imagemagick x11-utils
# Y otra vez por contenedor, con red: ./gradlew prepareClientRun, que baja los recursos del juego (800 MB, un par de minutos)
# Para grabar lo que suena: VOLUMEN=1.0 ALSOFT_DRIVERS=wave ALSOFT_CONF=archivo, con "[wave]" y "file = salida.wav" dentro
R=$(git -C "$(dirname "${BASH_SOURCE[0]}")" rev-parse --show-toplevel); T=${T:-/tmp/cliente}; mkdir -p $T; PANT=:${PANT_N:-8}
espera(){ for i in $(seq ${3:-50}); do grep -qE "$2" $1 2>/dev/null && return 0; sleep 1; done; echo "no aparece: $2"; return 1; }
abre(){ # idioma (es_es, en_us). Tarda alrededor de minuto y medio: lanzarlo en su propia llamada
  mkdir -p $R/run; O=$R/run/options.txt; touch $O
  sed -i -E '/^(override|lang:|tutorialStep|pauseOnLostFocus|soundCategory_master|guiScale|maxFps|onboardAccessibility)/d' $O
  printf 'overrideWidth:1920\noverrideHeight:1080\nlang:%s\ntutorialStep:none\npauseOnLostFocus:false\nsoundCategory_master:%s\nguiScale:0\nmaxFps:60\nonboardAccessibility:false\n' ${1:-es_es} ${VOLUMEN:-0.0} >> $O
  Xvfb $PANT -screen 0 1920x1080x24 +extension GLX > $T/xvfb.log 2>&1 & echo $! > $T/xvfb.pid; sleep 1; : > $T/cliente.log
  ( cd $R; DISPLAY=$PANT LIBGL_ALWAYS_SOFTWARE=1 setsid ./gradlew runClient --offline > $T/cliente.log 2>&1 & echo $! > $T/cliente.pid )
  espera $T/cliente.log 'Sound engine started|BUILD FAILED|OpenAL|Created: .*gui.png' 110; }
en(){ DISPLAY=$PANT "$@"; }
pon(){ local W=$(en xdotool search --name Minecraft | head -1); en xdotool windowmove $W 0 0 windowsize $W 1920 1080; }  # sin esto los clics caen mal
cl(){ en xdotool mousemove $1 $2; sleep .3; en xdotool click ${3:-1}; sleep .3; }   # x y [boton]
te(){ en xdotool key $1; sleep .3; }
fo(){ en import -window root $T/$1.png; echo $T/$1.png; }
graba(){ ffmpeg -y -loglevel error -f x11grab -framerate 15 -video_size 1920x1080 -i $PANT -t $2 -c:v libx264 -preset ultrafast -qp 18 $T/$1.mp4 & }
quejas(){ grep -hE "Exception|/ERROR|/WARN" $T/cliente.log | grep -vE "authlib|ggdrasil|UnknownHost|OpenAL|ALSA|SoundSystem|goat_horn|Sampler2|Assets URL|public key|Unable to parse|narrator|Realms|experimental" | sort | uniq -c | sort -rn | cut -c1-230 | head -${1:-12}; }
cierra(){ local W=$(pgrep -f "$R/build/moddev/clientRunVmArgs"); [ -n "$W" ] && kill $W; sleep 3; [ -f $T/xvfb.pid ] && kill $(cat $T/xvfb.pid) 2>/dev/null; rm -f $T/xvfb.pid; }
