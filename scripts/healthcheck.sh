#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# Health check script for CI/CD, load balancers, or cron monitoring
# Returns 0 if all services healthy, 1 if any are down
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

BASE_URL="${API_BASE_URL:-http://localhost:8080}"
PASS=0; FAIL=0

check() {
  local name="$1" url="$2"
  if curl -sf --max-time 5 "$url" > /dev/null 2>&1; then
    echo "✅ [OK]   $name"
    ((PASS++)) || true
  else
    echo "❌ [FAIL] $name → $url"
    ((FAIL++)) || true
  fi
}

echo "── Skillnex Health Check ($(date)) ──────────────────────"
check "Backend Actuator"   "${BASE_URL}/actuator/health"
check "Auth Register Route" "${BASE_URL}/api/auth/register" || true  # POST endpoint, 405 is OK
check "MySQL (via JPA)"    "${BASE_URL}/actuator/health/db"
echo "────────────────────────────────────────────────────────"
echo "Passed: ${PASS}  |  Failed: ${FAIL}"

[ "$FAIL" -eq 0 ]
