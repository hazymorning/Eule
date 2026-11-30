#!/usr/bin/env bash
# Repairs the sandbox toolchain after a reset. Idempotent. Run as root:
#   bash /home/user/Eule-workspace/evidence/toolchain/setup-sandbox.sh
# Installs the Android SDK to /opt/android-sdk, exports ANDROID_HOME for every
# shell, and configures the Maven Central mirror and download retries for Gradle
# and Robolectric outside every repository. Versions: see versions.md next to it.
set -euo pipefail

SDK="${ANDROID_SDK_DIR:-/opt/android-sdk}"
CMDLINE_ZIP=commandlinetools-linux-15859902_latest.zip
CMDLINE_SHA256=4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583
PACKAGES=("cmdline-tools;latest" "platform-tools" "platforms;android-37.2" "build-tools;37.0.0" "build-tools;36.0.0")
MIRROR=https://maven-central.storage-download.googleapis.com/maven2/

# 1. Android SDK (command-line tools from dl.google.com, checksum from developer.android.com/studio)
if [ ! -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ] || [ ! -d "$SDK/platforms/android-37.2" ]; then
  work=$(mktemp -d /tmp/android-cmdline.XXXXXX)
  curl -sSfL -o "$work/$CMDLINE_ZIP" "https://dl.google.com/android/repository/$CMDLINE_ZIP"
  echo "$CMDLINE_SHA256  $work/$CMDLINE_ZIP" | sha256sum -c -
  unzip -q "$work/$CMDLINE_ZIP" -d "$work/bootstrap"
  mkdir -p "$SDK"
  yes | "$work/bootstrap/cmdline-tools/bin/sdkmanager" --sdk_root="$SDK" --licenses >/dev/null || true
  "$work/bootstrap/cmdline-tools/bin/sdkmanager" --sdk_root="$SDK" "${PACKAGES[@]}" >/dev/null
  rm -rf "$work"
fi
yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" --licenses >/dev/null 2>&1 || true

# 2. ANDROID_HOME and PATH for every future shell (login, interactive and non-interactive bash)
if [ "${SKIP_PROFILE:-0}" != 1 ]; then
  cat > /etc/profile.d/android-sdk.sh <<EOF
export ANDROID_HOME=$SDK
export ANDROID_SDK_ROOT=$SDK
export PATH="\$ANDROID_HOME/cmdline-tools/latest/bin:\$ANDROID_HOME/platform-tools:\$PATH"
EOF
  if ! grep -q 'profile.d/android-sdk.sh' /root/.bashrc 2>/dev/null; then
    { printf '# Android SDK (before the non-interactive early return)\n[ -f /etc/profile.d/android-sdk.sh ] && . /etc/profile.d/android-sdk.sh\n'; cat /root/.bashrc 2>/dev/null; } > /root/.bashrc.new
    mv /root/.bashrc.new /root/.bashrc
  fi
  grep -q '^ANDROID_HOME=' /etc/environment || printf 'ANDROID_HOME=%s\nANDROID_SDK_ROOT=%s\n' "$SDK" "$SDK" >> /etc/environment
fi

# 3. Maven Central mirror for Gradle and Robolectric, outside every repository
if [ "${SKIP_GRADLE:-0}" != 1 ]; then
  mkdir -p /root/.gradle/init.d
  cat > /root/.gradle/init.d/maven-central-mirror.gradle <<EOF
// Sandbox only, kept outside every repository on purpose.
// Maven Central intermittently answers 429 in this sandbox. Wherever a build
// declares Maven Central, insert Google's Maven Central mirror directly in front
// of it. Central stays as the fallback for artifacts the mirror does not have yet
// (fresh releases can lag). Robolectric's runtime download of android-all jars
// is pointed at the mirror as well.
def mirrorName = 'MavenCentralMirror'
def mirrorUrl = '$MIRROR'
def centralHosts = ['repo.maven.apache.org', 'repo1.maven.org'] as Set

def insertMirror = { RepositoryHandler repos ->
    if (repos.findByName(mirrorName) != null) return
    int index = repos.findIndexOf { r ->
        r instanceof MavenArtifactRepository && r.url != null && centralHosts.contains(r.url.host)
    }
    if (index < 0) return
    def mirror = repos.maven { name = mirrorName; url = mirrorUrl }
    repos.remove(mirror)
    repos.add(index, mirror)
}

settingsEvaluated { settings ->
    insertMirror(settings.pluginManagement.repositories)
    insertMirror(settings.dependencyResolutionManagement.repositories)
}

gradle.lifecycle.afterProject { project ->
    insertMirror(project.repositories)
}

gradle.lifecycle.beforeProject { project ->
    project.tasks.withType(Test).configureEach {
        systemProperty 'robolectric.dependency.repo.url', mirrorUrl
        systemProperty 'robolectric.dependency.repo.id', 'maven-central-mirror'
    }
}
EOF
  touch /root/.gradle/gradle.properties
  if ! grep -q 'org.gradle.internal.repository.max.tentatives' /root/.gradle/gradle.properties; then
    cat >> /root/.gradle/gradle.properties <<'EOF'
# Sandbox only: Maven Central answers 429 intermittently; retry longer before giving up.
systemProp.org.gradle.internal.repository.max.tentatives=8
systemProp.org.gradle.internal.repository.initial.backoff=1000
EOF
  fi
fi

"$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" --list_installed 2>/dev/null | grep -E 'platforms|build-tools|platform-tools|cmdline-tools' || true
