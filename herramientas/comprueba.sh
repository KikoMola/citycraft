# Compila, pasa las pruebas y dice cuantas. Si no compila lo dice, y no cuenta las de la vez anterior
cd "$(dirname "$0")/.." || exit 1
rm -rf build/test-results/test
./gradlew build ${LINEA:---offline} -q 2>&1 | grep -vE "^\s*$|Picked up|deprecat" | head -${1:-40}
bien=${PIPESTATUS[0]}
[ -d build/test-results/test ] || { echo "NO COMPILA"; exit 1; }
python3 - <<'P'
import glob,re
t=f=0
for p in glob.glob('build/test-results/test/*.xml'):
    m=re.search(r'tests="(\d+)" skipped="\d+" failures="(\d+)" errors="(\d+)"',open(p).read()); t+=int(m[1]); f+=int(m[2])+int(m[3])
print('jar',[p.split('/')[-1] for p in glob.glob('build/libs/*.jar')],'pruebas',t,'fallos',f)
P
exit "$bien"
