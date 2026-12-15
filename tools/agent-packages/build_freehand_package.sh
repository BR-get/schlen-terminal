#!/usr/bin/env bash
set -euo pipefail

# Build a shared aarch64-alpine-musl Freehand package from source.
# Heavy downloads/builds should be run on the remote builder, not on-device.
REPO_URL="${FREEHAND_REPO_URL:-https://github.com/microsoft/FreeHand.git}"
SOURCE_DIR="${FREEHAND_SOURCE_DIR:-/root/schlen-build/freehand-src}"
OUT_DIR="${1:-/root/schlen-build/agent-packages}"
VERSION="${FREEHAND_VERSION:-0.1.0}"
COMMIT="${FREEHAND_COMMIT:-main}"
PYVER="${PYTHON_VERSION:-3.14}"
ABI="${PYTHON_ABI:-cp314}"
WORK="${OUT_DIR}/work-freehand"

mkdir -p "${OUT_DIR}" "${WORK}/wheels" "${WORK}/stage/payload/bin" "${WORK}/stage/payload/python" "${WORK}/stage/config/prompt-layers" "${WORK}/stage/licenses"

if [ "${FREEHAND_SKIP_GIT:-0}" = "1" ]; then
  RESOLVED_COMMIT="${FREEHAND_COMMIT:-source-tarball}"
else
  if [ ! -d "${SOURCE_DIR}/.git" ]; then
    git clone "${REPO_URL}" "${SOURCE_DIR}"
  fi
  git -C "${SOURCE_DIR}" fetch --depth 1 origin "${COMMIT}"
  git -C "${SOURCE_DIR}" checkout --detach FETCH_HEAD
  RESOLVED_COMMIT="$(git -C "${SOURCE_DIR}" rev-parse HEAD)"
fi

if [ -n "${FREEHAND_PREBUILT_WHEELS:-}" ]; then
  cp "${FREEHAND_PREBUILT_WHEELS}"/*.whl "${WORK}/wheels/"
else
  python3 -m pip wheel --no-deps --wheel-dir "${WORK}/wheels" "${SOURCE_DIR}"
  # Collect Linux aarch64 musl wheels for base runtime dependencies.
  python3 -m pip download --dest "${WORK}/wheels" \
    --only-binary=:all: \
    --platform musllinux_1_2_aarch64 \
    --implementation cp \
    --python-version "${PYVER}" \
    --abi "${ABI}" \
    "prompt_toolkit>=3.0.43" "rich>=13.7" "pillow>=12.3" || \
    echo "WARN: some dependency wheels need an Alpine aarch64 builder" >&2
fi

cat > "${WORK}/stage/payload/bin/freehand" <<'EOF'
#!/bin/sh
SELF="$0"
if command -v readlink >/dev/null 2>&1; then
  RESOLVED="$(readlink -f "$SELF" 2>/dev/null || true)"
  [ -n "$RESOLVED" ] && SELF="$RESOLVED"
fi
ROOT="$(CDPATH= cd -- "$(dirname -- "$SELF")/../.." && pwd)"
PYTHONPATH="$ROOT/site-packages${PYTHONPATH:+:$PYTHONPATH}" exec python3 -c 'from freehand.cli import main; main()' "$@"
EOF
chmod +x "${WORK}/stage/payload/bin/freehand"

cat > "${WORK}/stage/install.sh" <<'EOF'
#!/bin/sh
set -e
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
mkdir -p "${ROOT}/site-packages"
python3 -m pip install --no-index --no-deps --target "${ROOT}/site-packages" "${ROOT}"/payload/python/*.whl
mkdir -p "${HOME}/.freehand"
if ! grep -q 'schlen-runtime-context' "${HOME}/.freehand/AGENTS.md" 2>/dev/null; then
  printf '\n<!-- schlen-runtime-context -->\n' >> "${HOME}/.freehand/AGENTS.md"
  cat "${ROOT}/config/prompt-layers/runtime-context.md" >> "${HOME}/.freehand/AGENTS.md"
fi
mkdir -p /usr/local/bin
cat > /usr/local/bin/freehand <<'WRAP'
#!/bin/sh
ROOT="__ROOT__"
PYTHONPATH="$ROOT/site-packages${PYTHONPATH:+:$PYTHONPATH}" exec python3 -c 'from freehand.cli import main; main()' "$@"
WRAP
sed -i "s|__ROOT__|${ROOT}|g" /usr/local/bin/freehand
chmod +x /usr/local/bin/freehand
EOF
chmod +x "${WORK}/stage/install.sh"

cat > "${WORK}/stage/config/prompt-layers/runtime-context.md" <<'EOF'
You are running inside a Schlen Terminal container instance.
Use the workspace and runtime paths provided by the instance context.
Do not assume host-specific paths or services that are not advertised.
EOF

cp "${SOURCE_DIR}/LICENSE" "${WORK}/stage/licenses/FreeHand-LICENSE" 2>/dev/null || true
cp "${SOURCE_DIR}/THIRD_PARTY_NOTICES.md" "${WORK}/stage/licenses/FreeHand-THIRD_PARTY_NOTICES.md" 2>/dev/null || true

cp -r "${WORK}/wheels/." "${WORK}/stage/payload/python/" 2>/dev/null || true

ARTIFACT="freehand-${VERSION}-aarch64-musl-alpine.tar.zst"
(
  cd "${WORK}/stage"
  find . -type f ! -name checksums.sha256 -print0 | sort -z | xargs -0 sha256sum > checksums.sha256
)
tar --zstd -cf "${OUT_DIR}/${ARTIFACT}" -C "${WORK}/stage" .
SHA="$(sha256sum "${OUT_DIR}/${ARTIFACT}" | awk '{print $1}')"

cat > "${OUT_DIR}/freehand-${VERSION}.manifest.json" <<EOF
{
  "schemaVersion": 1,
  "id": "freehand",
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
  "buildCommand": "tools/agent-packages/build_freehand_package.sh",
  "installStrategy": "wheel-venv-python",
  "configProjection": "~/.freehand",
  "promptLayerIds": ["schlen-runtime-context"],
  "optionalDependencies": ["anthropic (jiter musllinux aarch64 wheel pending)"],
  "license": "MIT"
}
EOF

echo "PACKAGE=${OUT_DIR}/${ARTIFACT}"
echo "MANIFEST=${OUT_DIR}/freehand-${VERSION}.manifest.json"
