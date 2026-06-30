#!/bin/bash
# ============================================
# HR Auth Service — Build & Run
# ============================================
# Usage: bash setup.sh
# ============================================

set -e

echo "🔐 HR Authentication Service"
echo "=============================="
echo ""

# ─── Load environment variables from .env ──────────────────────────────────────
if [ -f ".env" ]; then
    echo "✅ Loading environment variables from .env..."
    set -a              # automatically export all variables
    source .env
    set +a              # stop auto-exporting
    echo "   DB_HOST       = ${DB_HOST}"
    echo "   DB_PORT       = ${DB_PORT}"
    echo "   DB_NAME       = ${DB_NAME}"
    echo "   MAIL_USERNAME = ${MAIL_USERNAME}"
    echo "   JWT_SECRET    = [SET — ${#JWT_SECRET} chars]"
    echo ""
else
    echo "⚠️  WARNING: .env file not found! Make sure environment variables are set."
    echo "   Expected file: $(pwd)/.env"
    echo ""
fi

# ─── Validate required environment variables ────────────────────────────────────
MISSING=0
for VAR in JWT_SECRET DB_HOST DB_PORT DB_NAME DB_USERNAME DB_PASSWORD MAIL_USERNAME MAIL_PASSWORD; do
    if [ -z "${!VAR}" ]; then
        echo "❌ Missing required environment variable: $VAR"
        MISSING=1
    fi
done

if [ "$MISSING" -eq 1 ]; then
    echo ""
    echo "❌ Cannot start — required environment variables are missing."
    echo "   Create a .env file in the project root with all required values."
    exit 1
fi

# ─── Check Java ─────────────────────────────────────────────────────────────────
if ! command -v java &> /dev/null; then
    echo "❌ Java is not installed. Please install Java 21+."
    exit 1
fi

echo "✅ Java version: $(java -version 2>&1 | head -1)"

# ─── Build & Run ────────────────────────────────────────────────────────────────
echo ""
echo "📦 Building project..."
mvn clean package -DskipTests -q

echo ""
echo "🚀 Starting application..."
echo "   → API:       http://localhost:8080"
echo "   → Swagger:   http://localhost:8080/swagger-ui.html"
echo "   → Health:    http://localhost:8080/actuator/health"
echo ""

mvn spring-boot:run
