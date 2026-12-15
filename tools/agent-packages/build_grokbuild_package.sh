#!/usr/bin/env bash
set -euo pipefail

# Build a shared aarch64-alpine-musl Grok Build package from source.
# Heavy installs/builds belong on the remote builder, not on-device.
REPO_URL="${GROKBUILD_REPO_URL:-https://github.com/xai-org/grok-build.git}"
SOURCE_DIR="${GROKBUILD_SOURCE_DIR:-/root/schlen-build/grok-build-src}"
OUT_DIR="${1:-/root/schlen-build/agent-packages}"
COMMIT="${GROKBUILD_COMMIT:-2bdd1d6a6369de0e8c68132ea4539e9abd9e14a8}"
TARGET="${GROKBUILD_TARGET:-aarch64-unknown-linux-musl}"
RUST_TOOLCHAIN="${GROKBUILD_RUST_TOOLCHAIN:-1.94.0}"
VERSION="${GROKBUILD_VERSION:-}"
CACHE_DIR="${GROKBUILD_CACHE_DIR:-${OUT_DIR}/.cache}"
WORK="${OUT_DIR}/work-grokbuild"
STAGE="${WORK}/stage"

mkdir -p "${OUT_DIR}" "${CACHE_DIR}" "${STAGE}/payload/bin" "${STAGE}/config/prompt-layers" "${STAGE}/licenses"

if [ "${GROKBUILD_SKIP_GIT:-0}" = "1" ]; then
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
  VERSION="$(sed -n 's/^version = "\(.*\)"/\1/p' "${SOURCE_DIR}/crates/codegen/xai-grok-pager-bin/Cargo.toml" | head -1)"
fi

export CARGO_HOME="${CARGO_HOME:-$HOME/.cargo}"
export RUSTUP_HOME="${RUSTUP_HOME:-$HOME/.rustup}"
export PATH="${CARGO_HOME}/bin:$PATH"

if ! command -v rustup >/dev/null 2>&1; then
  curl -fsSL https://sh.rustup.rs | sh -s -- -y --profile minimal --default-toolchain "${RUST_TOOLCHAIN}"
  export PATH="${CARGO_HOME}/bin:$PATH"
fi
rustup toolchain install "${RUST_TOOLCHAIN}" --profile minimal --target "${TARGET}"
rustup target add --toolchain "${RUST_TOOLCHAIN}" "${TARGET}" >/dev/null 2>&1 || true

if [ -z "${PROTOC:-}" ]; then
  if command -v protoc >/dev/null 2>&1; then
    PROTOC="$(command -v protoc)"
  else
    case "$(uname -m)" in
      x86_64) PROTOC_PLATFORM="linux-x86_64" ;;
      aarch64|arm64) PROTOC_PLATFORM="linux-aarch_64" ;;
      *) echo "Unsupported protoc host architecture: $(uname -m)" >&2; exit 1 ;;
    esac
    PROTOC_DIR="${CACHE_DIR}/protoc-29.3-${PROTOC_PLATFORM}"
    if [ ! -x "${PROTOC_DIR}/bin/protoc" ]; then
      mkdir -p "${PROTOC_DIR}"
      curl -fsSL "https://github.com/protocolbuffers/protobuf/releases/download/v29.3/protoc-29.3-${PROTOC_PLATFORM}.zip" -o "${PROTOC_DIR}/protoc.zip"
      unzip -oq "${PROTOC_DIR}/protoc.zip" -d "${PROTOC_DIR}"
      rm -f "${PROTOC_DIR}/protoc.zip"
    fi
    PROTOC="${PROTOC_DIR}/bin/protoc"
  fi
fi
export PROTOC

BUILD_CMD=(cargo build)
MUSL_CC="${GROKBUILD_MUSL_CC:-}"
if [ -z "${MUSL_CC}" ]; then
  for candidate in aarch64-linux-musl-gcc /opt/aarch64-linux-musl-cross/bin/aarch64-linux-musl-gcc; do
    if command -v "${candidate}" >/dev/null 2>&1 || [ -x "${candidate}" ]; then
      MUSL_CC="$(command -v "${candidate}" 2>/dev/null || printf '%s' "${candidate}")"
      break
    fi
  done
fi

if [ -n "${MUSL_CC}" ]; then
  TARGET_ENV="aarch64_unknown_linux_musl"
  if [ -n "${GROKBUILD_MUSL_AR:-}" ]; then
    MUSL_AR="${GROKBUILD_MUSL_AR}"
  elif [ "${MUSL_CC%gcc}" != "${MUSL_CC}" ]; then
    MUSL_AR="${MUSL_CC%gcc}ar"
  else
    MUSL_AR="$(dirname "${MUSL_CC}")/aarch64-linux-musl-ar"
  fi
  WRAP_DIR="${WORK}/tools"
  mkdir -p "${WRAP_DIR}"
  cat > "${WRAP_DIR}/musl-u-int-compat.h" <<'EOF'
#include <stdint.h>
typedef uint8_t u_int8_t;
typedef uint16_t u_int16_t;
typedef uint32_t u_int32_t;
typedef uint64_t u_int64_t;
EOF
  cat > "${WRAP_DIR}/musl-cc" <<EOF
#!/bin/sh
need_compat=0
for arg in "\$@"; do
  case "\$arg" in
    *sqlite-vec.c) need_compat=1 ;;
  esac
done
if [ "\$need_compat" = "1" ]; then
  exec "${MUSL_CC}" -include "${WRAP_DIR}/musl-u-int-compat.h" "\$@"
else
  exec "${MUSL_CC}" "\$@"
fi
EOF
  chmod +x "${WRAP_DIR}/musl-cc"
  export CARGO_TARGET_AARCH64_UNKNOWN_LINUX_MUSL_LINKER="${WRAP_DIR}/musl-cc"
  export "CC_${TARGET_ENV}=${WRAP_DIR}/musl-cc"
  export "AR_${TARGET_ENV}=${MUSL_AR}"
  echo "CROSS_CC=${MUSL_CC} AR=${MUSL_AR}"
elif command -v cargo-zigbuild >/dev/null 2>&1 && command -v zig >/dev/null 2>&1; then
  BUILD_CMD=(cargo zigbuild)
  echo "CROSS_CC=zig"
else
  echo "No aarch64-linux-musl cross compiler found." >&2
  echo "Install aarch64-linux-musl-gcc or zig + cargo-zigbuild, or set GROKBUILD_MUSL_CC." >&2
  exit 1
fi

if [ -z "${GROKBUILD_RG_PATH:-}" ] && [ -n "${MUSL_CC}" ]; then
  RG_ROOT="${CACHE_DIR}/ripgrep-15.0.0-${TARGET}"
  RG_BIN="${RG_ROOT}/bin/rg"
  if [ ! -x "${RG_BIN}" ]; then
    echo "Building musl ripgrep 15.0.0 for ${TARGET}..."
    CARGO_TARGET_DIR="${WORK}/ripgrep-target" cargo install ripgrep --version 15.0.0 --locked --target "${TARGET}" --root "${RG_ROOT}"
  fi
  GROKBUILD_RG_PATH="${RG_BIN}"
fi

if [ -n "${GROKBUILD_RG_PATH:-}" ]; then
  export GROK_TOOLS_BUNDLE_RG_PATH="${GROKBUILD_RG_PATH}"
  export GROK_SHELL_BUNDLE_RG_PATH="${GROKBUILD_RG_PATH}"
fi

if [ -n "${OPENSSL_DIR:-}" ]; then
  export OPENSSL_DIR
  export PKG_CONFIG_ALLOW_CROSS=1
fi

export CARGO_TARGET_DIR="${GROKBUILD_TARGET_DIR:-${WORK}/target}"

(
  cd "${SOURCE_DIR}"
  "${BUILD_CMD[@]}" --locked --release --target "${TARGET}" -p xai-grok-pager-bin
)

BIN="${CARGO_TARGET_DIR}/${TARGET}/release/xai-grok-pager"
if [ ! -f "${BIN}" ]; then
  echo "Grok Build artifact missing: ${BIN}" >&2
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

cp "${BIN}" "${STAGE}/payload/bin/grok"
chmod 0755 "${STAGE}/payload/bin/grok"
cp "${SOURCE_DIR}/LICENSE" "${STAGE}/licenses/GrokBuild-LICENSE"
for extra in THIRD-PARTY-NOTICES THIRD_PARTY_NOTICES NOTICE; do
  if [ -f "${SOURCE_DIR}/${extra}" ]; then
    cp "${SOURCE_DIR}/${extra}" "${STAGE}/licenses/GrokBuild-${extra}"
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
mkdir -p "${HOME}/.grok/rules"
RULE="${HOME}/.grok/rules/schlen-runtime-context.md"
if ! grep -q 'schlen-runtime-context' "${RULE}" 2>/dev/null; then
  {
    printf '<!-- schlen-runtime-context -->\n'
    cat "${ROOT}/config/prompt-layers/runtime-context.md"
  } > "${RULE}"
fi
mkdir -p /usr/local/bin
cat > /usr/local/bin/grok <<'WRAP'
#!/bin/sh
exec "__ROOT__/payload/bin/grok" "$@"
WRAP
sed -i "s|__ROOT__|${ROOT}|g" /usr/local/bin/grok
chmod +x /usr/local/bin/grok
EOF
chmod +x "${STAGE}/install.sh"

ARTIFACT="grok-build-${VERSION}-aarch64-musl-alpine.tar.zst"
(
  cd "${STAGE}"
  find . -type f ! -name checksums.sha256 -print0 | sort -z | xargs -0 sha256sum > checksums.sha256
)
tar --zstd -cf "${OUT_DIR}/${ARTIFACT}" -C "${STAGE}" .
SHA="$(sha256sum "${OUT_DIR}/${ARTIFACT}" | awk '{print $1}')"

cat > "${OUT_DIR}/grok-build-${VERSION}.manifest.json" <<EOF
{
  "schemaVersion": 1,
  "id": "grok-build",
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
  "buildCommand": "tools/agent-packages/build_grokbuild_package.sh",
  "installStrategy": "rust-musl-compiled-binary",
  "configProjection": "~/.grok",
  "promptLayerIds": ["schlen-runtime-context"],
  "license": "Apache-2.0"
}
EOF

echo "PACKAGE=${OUT_DIR}/${ARTIFACT}"
echo "MANIFEST=${OUT_DIR}/grok-build-${VERSION}.manifest.json"
