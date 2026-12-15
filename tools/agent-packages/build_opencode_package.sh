#!/usr/bin/env bash
set -euo pipefail

# Build a shared aarch64-alpine-musl OpenCode package from source.
# Heavy installs/builds belong on the remote builder, not on-device.
REPO_URL="${OPENCODE_REPO_URL:-https://github.com/anomalyco/opencode.git}"
SOURCE_DIR="${OPENCODE_SOURCE_DIR:-/root/schlen-build/opencode-src}"
OUT_DIR="${1:-/root/schlen-build/agent-packages}"
COMMIT="${OPENCODE_COMMIT:-216c0dd36820fe4b43cb978fe9ae2ad36192d111}"
TARGET="${OPENCODE_TARGET:-linux-arm64-musl}"
BUN_VERSION="${OPENCODE_BUN_VERSION:-1.4.4}"
BUN_BIN="${OPENCODE_BUN_BIN:-}"
VERSION="${OPENCODE_VERSION:-}"
BUILD_ARGS="${OPENCODE_BUILD_ARGS:---skip-web-ui}"
CACHE_DIR="${OPENCODE_CACHE_DIR:-${OUT_DIR}/.cache}"
WORK="${OUT_DIR}/work-opencode"
STAGE="${WORK}/stage"

mkdir -p "${OUT_DIR}" "${CACHE_DIR}" "${STAGE}/payload/bin" "${STAGE}/config/prompt-layers" "${STAGE}/licenses"

if [ "${OPENCODE_SKIP_GIT:-0}" = "1" ]; then
  RESOLVED_COMMIT="${COMMIT}"
  if [ -d "${SOURCE_DIR}/.git" ]; then
    RESOLVED_COMMIT="$(git -C "${SOURCE_DIR}" rev-parse HEAD)"
  fi
else
  if [ ! -d "${SOURCE_DIR}/.git" ]; then
    git clone --filter=blob:none --no-checkout "${REPO_URL}" "${SOURCE_DIR}"
  fi
  git -C "${SOURCE_DIR}" fetch --depth 1 origin "${COMMIT}"
  git -C "${SOURCE_DIR}" checkout --detach FETCH_HEAD
  RESOLVED_COMMIT="$(git -C "${SOURCE_DIR}" rev-parse HEAD)"
fi

if [ -z "${VERSION}" ]; then
  VERSION="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["version"])' "${SOURCE_DIR}/packages/cli/package.json")"
fi

if [ -z "${BUN_BIN}" ]; then
  if command -v bun >/dev/null 2>&1 && [ "$(bun --version 2>/dev/null || true)" = "${BUN_VERSION}" ]; then
    BUN_BIN="$(command -v bun)"
  else
    BUN_CACHE="${CACHE_DIR}/bun-v${BUN_VERSION}"
    BUN_BIN="${BUN_CACHE}/bun-linux-x64/bun"
    if [ ! -x "${BUN_BIN}" ]; then
      mkdir -p "${BUN_CACHE}"
      curl -fsSL "https://github.com/oven-sh/bun/releases/download/bun-v${BUN_VERSION}/bun-linux-x64.zip" -o "${BUN_CACHE}/bun.zip"
      unzip -oq "${BUN_CACHE}/bun.zip" -d "${BUN_CACHE}"
      rm -f "${BUN_CACHE}/bun.zip"
    fi
  fi
fi

ACTUAL_BUN="$("${BUN_BIN}" --version)"
if [ "${ACTUAL_BUN}" != "${BUN_VERSION}" ]; then
  echo "OpenCode requires bun ${BUN_VERSION}, got ${ACTUAL_BUN} from ${BUN_BIN}" >&2
  exit 1
fi
export PATH="$(dirname "${BUN_BIN}"):${PATH}"

export OPENCODE_TARGET="${TARGET}"
(
  cd "${SOURCE_DIR}"
  "${BUN_BIN}" install --frozen-lockfile
  cd "${SOURCE_DIR}/packages/cli"
  # BUILD_ARGS is intentionally word-split so callers can pass multiple flags.
  # shellcheck disable=SC2086
  "${BUN_BIN}" run script/build.ts ${BUILD_ARGS} --outdir="${WORK}/dist"
)

BIN="${WORK}/dist/cli-${TARGET}/bin/opencode"
if [ ! -f "${BIN}" ]; then
  echo "OpenCode build artifact missing: ${BIN}" >&2
  exit 1
fi
if command -v file >/dev/null 2>&1; then
  FILE_INFO="$(file "${BIN}")"
  echo "ARTIFACT_FILE=${FILE_INFO}"
  case "${FILE_INFO}" in
    *AArch64*|*aarch64*|*ARM\ aarch64*) ;;
    *) echo "WARN: artifact does not look like AArch64: ${FILE_INFO}" >&2 ;;
  esac
fi

cp "${BIN}" "${STAGE}/payload/bin/opencode"
chmod 0755 "${STAGE}/payload/bin/opencode"
cp "${SOURCE_DIR}/LICENSE" "${STAGE}/licenses/OpenCode-LICENSE"
for extra in THIRD_PARTY_NOTICES NOTICE; do
  if [ -f "${SOURCE_DIR}/${extra}" ]; then
    cp "${SOURCE_DIR}/${extra}" "${STAGE}/licenses/OpenCode-${extra}"
  fi
done

cat > "${STAGE}/config/prompt-layers/runtime-context.md" <<'EOF'
You are running inside a Schlen Terminal container instance.
Use the workspace and runtime paths provided by the instance context.
Do not assume host-specific paths or services that are not advertised.
EOF

cat > "${STAGE}/install.sh" <<'EOF'
#!/bin/sh
set -e
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
mkdir -p "${HOME}/.config/opencode"
if ! grep -q 'schlen-runtime-context' "${HOME}/.config/opencode/AGENTS.md" 2>/dev/null; then
  printf '\n<!-- schlen-runtime-context -->\n' >> "${HOME}/.config/opencode/AGENTS.md"
  cat "${ROOT}/config/prompt-layers/runtime-context.md" >> "${HOME}/.config/opencode/AGENTS.md"
fi
mkdir -p /usr/local/bin
cat > /usr/local/bin/opencode <<'WRAP'
#!/bin/sh
exec "__ROOT__/payload/bin/opencode" "$@"
WRAP
sed -i "s|__ROOT__|${ROOT}|g" /usr/local/bin/opencode
chmod +x /usr/local/bin/opencode
ln -sf opencode /usr/local/bin/opencode2
EOF
chmod +x "${STAGE}/install.sh"

ARTIFACT="opencode-${VERSION}-aarch64-musl-alpine.tar.zst"
(
  cd "${STAGE}"
  find . -type f ! -name checksums.sha256 -print0 | sort -z | xargs -0 sha256sum > checksums.sha256
)
tar --zstd -cf "${OUT_DIR}/${ARTIFACT}" -C "${STAGE}" .
SHA="$(sha256sum "${OUT_DIR}/${ARTIFACT}" | awk '{print $1}')"

cat > "${OUT_DIR}/opencode-${VERSION}.manifest.json" <<EOF
{
  "schemaVersion": 1,
  "id": "opencode",
  "version": "${VERSION}",
  "architecture": "aarch64",
  "libc": "musl",
  "distroFamily": "alpine",
  "runtimeTargets": ["PROOT", "QEMU_TCG"],
  "artifact": "${ARTIFACT}",
  "sha256": "${SHA}",
  "source": {
    "repository": "${REPO_URL}",
    "commit": "${RESOLVED_COMMIT}"
  },
  "buildCommand": "tools/agent-packages/build_opencode_package.sh",
  "installStrategy": "bun-compiled-musl-binary",
  "configProjection": "~/.config/opencode",
  "promptLayerIds": ["schlen-runtime-context"],
  "license": "MIT"
}
EOF

echo "PACKAGE=${OUT_DIR}/${ARTIFACT}"
echo "MANIFEST=${OUT_DIR}/opencode-${VERSION}.manifest.json"
