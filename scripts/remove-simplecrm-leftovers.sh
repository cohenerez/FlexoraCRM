#!/usr/bin/env bash
# Removes what is left of SimpleCRM.
#
# The earlier prune took out everything no request could reach. These files
# survived it because they are reachable - they have controllers - but the
# requests that reach them are for a sales CRM: customers and interaction
# logs, not participants and matches. Nothing in this product calls them.
#
# Two tables go with them, customers and interaction_log. Hibernate will not
# drop a table it no longer maps, so that part is SQL you run yourself; the
# statements are printed at the end.
#
# Dry run by default. Nothing is removed without --apply.
#
#   ./scripts/remove-simplecrm-leftovers.sh           what would go
#   ./scripts/remove-simplecrm-leftovers.sh --apply   actually remove it

set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

APPLY=false
for arg in "$@"; do
  case "$arg" in
    --apply) APPLY=true ;;
    *) echo "unknown argument: $arg" >&2; exit 2 ;;
  esac
done

B=backend/src/main/java/com/flexora/backend
FILES=(
  "$B/configuration/SeedData.java"
  "$B/controller/CustomerController.java"
  "$B/controller/InteractionLogController.java"
  "$B/dto/CustomerDTO.java"
  "$B/dto/InteractionLogDTO.java"
  "$B/mapper/CustomerMapper.java"
  "$B/mapper/InteractionLogMapper.java"
  "$B/model/Customer.java"
  "$B/model/InteractionLog.java"
  "$B/model/InteractionType.java"
  "$B/model/User.java"
  "$B/repository/CustomerRepository.java"
  "$B/repository/InteractionLogRepository.java"
  "$B/service/CustomerService.java"
  "$B/service/InteractionLogService.java"
  "$B/service/serviceImpl/CustomerServiceImpl.java"
  "$B/service/serviceImpl/InteractionLogServiceImpl.java"
)

# A survivor "refers to" one of these only if it imports the class outright,
# or sits in the same package and uses the bare name. Matching the bare name
# everywhere is what makes "User" collide with Spring's own User class; the
# last prune broke the other way, by looking only at imports and missing
# same-package uses. Both halves are needed.
PKG=com.flexora.backend

missing=0
for f in "${FILES[@]}"; do
  [[ -f "$f" ]] || { echo "already gone: $f"; missing=$((missing+1)); }
done

echo "--- checking that nothing surviving refers to these ---"
problems=0
while IFS= read -r survivor; do
  skip=false
  for f in "${FILES[@]}"; do [[ "$survivor" == "$f" ]] && skip=true && break; done
  $skip && continue
  sdir="$(dirname "$survivor")"
  for f in "${FILES[@]}"; do
    n="$(basename "$f" .java)"
    fdir="$(dirname "$f")"
    # the class's fully qualified name, from its path under the base package
    fqcn="$PKG.$(echo "${fdir#backend/src/main/java/com/flexora/backend/}" | tr '/' '.').$n"
    fqcn="${fqcn/../.}"
    if grep -qE "^import +${fqcn//./\\.} *;" "$survivor"; then
      echo "  STILL USED: $survivor imports $n"
      problems=$((problems+1))
    elif [[ "$sdir" == "$fdir" ]] && grep -qE "(^|[^A-Za-z0-9_.])${n}([^A-Za-z0-9_]|$)" "$survivor"; then
      echo "  STILL USED: $survivor is in the same package and uses $n"
      problems=$((problems+1))
    fi
  done
done < <(find backend/src -name "*.java" | sort)

if [[ $problems -gt 0 ]]; then
  echo
  echo "Refusing: $problems reference(s) above would be left dangling." >&2
  exit 1
fi
echo "  clean - nothing surviving imports them, and nothing in their own packages uses them"

echo
echo "--- ${#FILES[@]} files ---"
printf '%s\n' "${FILES[@]}"

if ! $APPLY; then
  echo
  echo "Dry run. Re-run with --apply to remove them."
  exit 0
fi

git rm -q "${FILES[@]}"
echo
echo "Removed. Then, once you are happy the app still builds and runs:"
cat <<'SQL'

  docker compose exec database psql -U postgres -d flexoracrm -c \
    'DROP TABLE IF EXISTS interaction_log; DROP TABLE IF EXISTS customers;'

SQL
