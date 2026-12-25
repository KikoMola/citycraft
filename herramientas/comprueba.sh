# Compila, pasa las pruebas y dice cuantas
cd "$(dirname "$0")/.." && ./gradlew build ${LINEA:---offline} -q 2>&1 | grep -vE "^\s*$|Picked up|deprecat" | head -${1:-40}; python3 - <<'P'
import glob,re
t=f=0
for p in glob.glob('build/test-results/test/*.xml'):
    m=re.search(r'tests="(\d+)" skipped="\d+" failures="(\d+)" errors="(\d+)"',open(p).read()); t+=int(m[1]); f+=int(m[2])+int(m[3])
print('jar',[p.split('/')[-1] for p in glob.glob('build/libs/*.jar')],'pruebas',t,'fallos',f)
P
