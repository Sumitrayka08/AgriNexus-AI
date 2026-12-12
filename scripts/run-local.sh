#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

load_env_file() {
  local file="$1"
  if [[ -f "$file" ]]; then
    echo "[env] Loading $file"
    set -a
    # shellcheck disable=SC1090
    source "$file"
    set +a
  fi
}

echo "=== AgriNexus AI Local Launcher (Linux/macOS) ==="

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java 17+ is required." >&2
  exit 1
fi
JAVA_MAJOR="$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | awk -F '.' '{print $1}')"
if [[ "${JAVA_MAJOR:-0}" -lt 17 ]]; then
  echo "ERROR: Java 17+ is required (found Java ${JAVA_MAJOR:-unknown})." >&2
  exit 1
fi
echo "[ok] Java $JAVA_MAJOR detected"

command -v node >/dev/null 2>&1 || { echo "ERROR: Node.js is required." >&2; exit 1; }
echo "[ok] Node.js $(node -v) detected"

PYTHON_BIN="python3"
command -v "$PYTHON_BIN" >/dev/null 2>&1 || PYTHON_BIN="python"
command -v "$PYTHON_BIN" >/dev/null 2>&1 || { echo "ERROR: Python 3 is required." >&2; exit 1; }
echo "[ok] $($PYTHON_BIN --version) detected"

load_env_file "$REPO_ROOT/.env"
load_env_file "$REPO_ROOT/backend/.env.local"
load_env_file "$REPO_ROOT/frontend/.env.local"

export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-dev}"
export AI_SERVICE_URL="${AI_SERVICE_URL:-http://localhost:8000}"
export VITE_API_BASE_URL="${VITE_API_BASE_URL:-http://localhost:8080/api}"

if [[ -z "${JWT_SECRET:-}" || "${#JWT_SECRET}" -lt 32 || "$JWT_SECRET" == replace-with* ]]; then
  echo "[warn] Generating ephemeral local JWT_SECRET for this session."
  export JWT_SECRET="$($PYTHON_BIN -c 'import secrets; print(secrets.token_urlsafe(32))')"
fi

AI_DIR="$REPO_ROOT/ai-services"
if [[ ! -x "$AI_DIR/venv/bin/python" ]]; then
  echo "[setup] Creating Python virtual environment in ai-services/venv..."
  "$PYTHON_BIN" -m venv "$AI_DIR/venv"
  "$AI_DIR/venv/bin/pip" install --upgrade pip
  "$AI_DIR/venv/bin/pip" install -r "$AI_DIR/requirements.txt"
fi

FRONTEND_DIR="$REPO_ROOT/frontend"
if [[ ! -d "$FRONTEND_DIR/node_modules" ]]; then
  echo "[setup] Installing frontend dependencies..."
  (cd "$FRONTEND_DIR" && npm ci)
fi

cleanup() {
  echo ""
  echo "Stopping AgriNexus AI local services..."
  kill "${AI_PID:-}" "${BACKEND_PID:-}" "${FRONTEND_PID:-}" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

(cd "$AI_DIR" && ./venv/bin/uvicorn app:app --host 0.0.0.0 --port 8000) &
AI_PID=$!

(cd "$REPO_ROOT/backend" && ./mvnw spring-boot:run) &
BACKEND_PID=$!

(cd "$FRONTEND_DIR" && npm run dev -- --port 5173) &
FRONTEND_PID=$!

echo "Services started:"
echo "  Frontend : http://localhost:5173"
echo "  Backend  : http://localhost:8080/api/health"
echo "  Swagger  : http://localhost:8080/swagger-ui.html"
echo "  AI Model : http://localhost:8000/health"

wait
