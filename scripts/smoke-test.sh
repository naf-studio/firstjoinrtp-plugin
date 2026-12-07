#!/usr/bin/env bash
set -euo pipefail

PLATFORM="${1:-paper}"
MC_VERSION="${2:-1.21.11}"
PLUGIN_JAR="${3:-}"
TIMEOUT_SECONDS="${SMOKE_TIMEOUT_SECONDS:-180}"
USER_AGENT="FirstJoinRTP-SmokeTest/2.0.0 (https://github.com/naf-studio/firstjoinrtp-plugin)"

if [[ "${PLATFORM}" != "paper" && "${PLATFORM}" != "folia" ]]; then
    echo "Unsupported platform: ${PLATFORM}. Expected 'paper' or 'folia'." >&2
    exit 1
fi

if [[ -z "${PLUGIN_JAR}" ]]; then
    PLUGIN_JAR="$(find target -maxdepth 1 -type f -name 'FirstJoinRTP-*.jar' ! -name 'original-*' | head -n 1)"
fi

if [[ -z "${PLUGIN_JAR}" || ! -f "${PLUGIN_JAR}" ]]; then
    echo "Plugin jar not found. Build the project first with ./mvnw clean package." >&2
    exit 1
fi

WORK_DIR="$(mktemp -d -t "firstjoinrtp-smoke-${PLATFORM}-XXXXXX")"
trap 'rm -rf "${WORK_DIR}"' EXIT

mkdir -p "${WORK_DIR}/plugins"
cp "${PLUGIN_JAR}" "${WORK_DIR}/plugins/"
echo "eula=true" > "${WORK_DIR}/eula.txt"

cat > "${WORK_DIR}/server.properties" <<'EOF'
online-mode=false
level-type=minecraft\:flat
generate-structures=false
spawn-protection=0
max-players=5
view-distance=4
simulation-distance=4
server-port=0
EOF

echo "Querying PaperMC Fill v3 API for ${PLATFORM} ${MC_VERSION}..."
API_URL="https://fill.papermc.io/v3/projects/${PLATFORM}/versions/${MC_VERSION}/builds/latest"
DOWNLOAD_URL="$(curl -fsSL -H "User-Agent: ${USER_AGENT}" "${API_URL}" | jq -r '.downloads["server:default"].url')"

if [[ -z "${DOWNLOAD_URL}" || "${DOWNLOAD_URL}" == "null" ]]; then
    echo "Failed to resolve server download URL from ${API_URL}." >&2
    exit 1
fi

SERVER_JAR="${WORK_DIR}/server.jar"
echo "Downloading ${DOWNLOAD_URL}..."
curl -fsSL -H "User-Agent: ${USER_AGENT}" -o "${SERVER_JAR}" "${DOWNLOAD_URL}"

LOG_FILE="${WORK_DIR}/console.log"
FIFO_FILE="${WORK_DIR}/stdin.fifo"
mkfifo "${FIFO_FILE}"

echo "Starting headless ${PLATFORM} ${MC_VERSION} server..."
(
    cd "${WORK_DIR}"
    exec java -Xms512M -Xmx1G -jar "${SERVER_JAR}" --nogui < "${FIFO_FILE}" > "${LOG_FILE}" 2>&1
) &
SERVER_PID=$!

exec 3>"${FIFO_FILE}"

ELAPSED=0
READY=0
while kill -0 "${SERVER_PID}" 2>/dev/null; do
    if grep -q "Done (" "${LOG_FILE}" 2>/dev/null; then
        READY=1
        break
    fi
    if (( ELAPSED >= TIMEOUT_SECONDS )); then
        echo "Server did not finish starting within ${TIMEOUT_SECONDS}s." >&2
        cat "${LOG_FILE}" >&2
        kill -9 "${SERVER_PID}" 2>/dev/null || true
        exit 1
    fi
    sleep 2
    ELAPSED=$((ELAPSED + 2))
done

if [[ "${READY}" -ne 1 ]]; then
    echo "Server exited prematurely before finishing startup." >&2
    cat "${LOG_FILE}" >&2
    exit 1
fi

echo "Server ready. Executing 'firstjoinrtp version' and stopping..."
echo "firstjoinrtp version" >&3
sleep 3
echo "stop" >&3
exec 3>&-

wait "${SERVER_PID}" || true

echo "Verifying startup and command logs..."
CLEAN_LOG_FILE="${WORK_DIR}/console-clean.log"
sed -E 's/\x1B\[[0-9;]*[[:alpha:]]//g' "${LOG_FILE}" > "${CLEAN_LOG_FILE}"

if ! grep -Eq "FirstJoinRTP v[0-9]+\.[0-9]+\.[0-9]+ enabled" "${CLEAN_LOG_FILE}"; then
    echo "Expected FirstJoinRTP enable log message was not found." >&2
    cat "${CLEAN_LOG_FILE}" >&2
    exit 1
fi

if ! grep -Eq "\[FirstJoinRTP\] FirstJoinRTP v[0-9]+\.[0-9]+\.[0-9]+" "${CLEAN_LOG_FILE}"; then
    echo "Expected '/firstjoinrtp version' output was not found." >&2
    cat "${CLEAN_LOG_FILE}" >&2
    exit 1
fi

if grep -E "Error occurred while enabling FirstJoinRTP|Could not load 'plugins/FirstJoinRTP" "${CLEAN_LOG_FILE}"; then
    echo "Plugin load or enable error detected in server logs." >&2
    cat "${CLEAN_LOG_FILE}" >&2
    exit 1
fi

echo "Smoke test passed for ${PLATFORM} ${MC_VERSION}."
