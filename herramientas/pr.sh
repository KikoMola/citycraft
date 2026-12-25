# pr.sh "titulo" cuerpo.md : sube la rama actual, abre la PR, espera a la CI y la fusiona. La rama ya tiene que estar confirmada
cd "$(dirname "$0")/.."; B=$(git branch --show-current); R=repos/KikoMola/citycraft
git push -q -u origin $B 2>&1 | grep -v remote; H=$(git rev-parse HEAD)
N=$(gh api $R/pulls -f title="$1" -f head=$B -f base=main -F body=@$2 -q .number) || exit 1; echo "PR #$N"
for i in $(seq 40); do sleep 10; X=$(gh api $R/commits/$H/check-runs -q '[.check_runs[]|.conclusion // "espera"]|join(" ")'); [ -n "$X" ] && ! grep -q espera <<<"$X" && break; done; echo "CI: $X"
[ -n "$X" ] && [ -z "$(tr ' ' '\n' <<<"$X" | grep -v success)" ] || exit 1
gh api -X PUT $R/pulls/$N/merge -f merge_method=merge -f sha=$H -q .message; git checkout -q main; git pull -q origin main 2>&1 | tail -1; git log --oneline -1
