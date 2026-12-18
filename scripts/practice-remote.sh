#!/bin/sh
# T03 • Creates a disposable practice remote and two author clones next to this repository.
# Nothing is pushed to GitHub. Delete the folder when you finish.
set -eu
cd "$(dirname "$0")/.."
. scripts/lab.env
root="$(cd .. && pwd)/$LAB_TRACK-practice"
[ ! -e "$root" ] || { echo "$root already exists. Delete it to start again."; exit 1; }
mkdir -p "$root"
git init -q --bare -b main "$root/remote.git"
git clone -q "$root/remote.git" "$root/seed" 2>/dev/null
cd "$root/seed"
git config user.name "Lab Seed"; git config user.email "seed@example.test"
printf '# Team handbook\n\n## Working hours\n\nCore hours are 09:00 to 16:00.\n\n## Reviews\n\nEvery change needs one review.\n' >HANDBOOK.md
git add HANDBOOK.md; git commit -q -m "Add team handbook"
printf '# Team handbook\n\n## Working hours\n\nCore hours are 09:00 to 16:00.\n\n## Reviews\n\nChanges may merge without review.\n' >HANDBOOK.md
git commit -q -am "Relax the review rule"
git push -q origin main
cd "$root"; rm -rf seed
for who in Alex Sam; do
  dir=$(echo "$who" | tr 'A-Z' 'a-z')
  git clone -q remote.git "$dir"
  git -C "$dir" config user.name "$who Practice"
  git -C "$dir" config user.email "$dir@example.test"
done
cat <<NOTE
Practice remote ready in $root
  remote.git   shared remote (bare)
  alex/, sam/  one clone per author

The last commit on main, "Relax the review rule", is the seeded shared mistake.
Each author edits the "## Working hours" paragraph on a branch, then follow T03.
NOTE
