#!/usr/bin/env bash
# How many bytes does a one-line code change push?
# Needs a local registry: docker run -d -p 5000:5000 registry:3
set -euo pipefail
cd "$(dirname "$0")/.."
store() { docker exec registry du -sb /var/lib/registry \
          2>/dev/null | cut -f1 || echo 0; }
push() {  # $1 = Dockerfile, $2 = image name, $3 = tag
  docker build -q -f "$1" -t "localhost:5000/$2:$3" . >/dev/null
  local before; before=$(store)
  docker push -q "localhost:5000/$2:$3" >/dev/null
  local after; after=$(store)
  printf '%-8s %-6s pushed %10d bytes\n' "$2" "$3" \
         $((after - before))
}
mvn -q -o package -DskipTests
push Dockerfile       layered v1
push Dockerfile.naive naive   v1
# One line of Java changes: the hand-off message
sed -i 's/A person from our team will reply soon/A person from our team will reply today/' \
    src/main/java/acme/SupportAgent.java
mvn -q -o package -DskipTests
push Dockerfile       layered v2
push Dockerfile.naive naive   v2
# Put the code back the way it was
sed -i 's/A person from our team will reply today/A person from our team will reply soon/' \
    src/main/java/acme/SupportAgent.java
mvn -q -o package -DskipTests
