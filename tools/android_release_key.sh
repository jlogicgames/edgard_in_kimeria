#!/usr/bin/env bash
# Creates the Android release key once and stores it as the repository secrets the release workflow reads (D178, #623).
#
# Run it yourself in a terminal (it asks for the key password), as the repository's account, which needs admin rights on
# the repository to set secrets (AGENTS.md: repo writes are made as a-merezany; the gh keyring entry has the old name):
#
#   GH_TOKEN=$(gh auth token --user a-merezhanyi) tools/android_release_key.sh [keystore-path]
#
# The keystore defaults to ~/.kimeria/kimeria-release.p12 and is never overwritten. Passwords reach keytool and gh through
# the environment or stdin, never through argv, so `ps` does not show them. Back the file and the password up outside GitHub:
# without them no later release installs over an earlier one, and the package name's registration depends on the key.
set -euo pipefail

REPO="jlogicgames/edgard_in_kimeria"
ALIAS="kimeria"
KEYSTORE="${1:-$HOME/.kimeria/kimeria-release.p12}"

for tool in keytool gh base64; do
  command -v "$tool" > /dev/null || { echo "Missing tool: $tool" >&2; exit 1; }
done
if [ -e "$KEYSTORE" ]; then
  echo "Refusing to continue: $KEYSTORE already exists (this script never overwrites a key)." >&2
  exit 1
fi

umask 077
KEYDIR="$(dirname "$KEYSTORE")"
if [ ! -d "$KEYDIR" ]; then
  mkdir -p "$KEYDIR"
  chmod 700 "$KEYDIR"
fi

IFS= read -r -s -p "Key password (at least 6 characters): " KEY_PASSWORD; echo
IFS= read -r -s -p "Repeat it: " KEY_PASSWORD_AGAIN; echo
if [ "$KEY_PASSWORD" != "$KEY_PASSWORD_AGAIN" ]; then
  echo "The passwords differ." >&2
  exit 1
fi
if [ "${#KEY_PASSWORD}" -lt 6 ]; then
  echo "keytool needs at least 6 characters." >&2
  exit 1
fi
unset KEY_PASSWORD_AGAIN
export KEY_PASSWORD

# PKCS12 uses one password for the store and the key.
keytool -genkeypair -keystore "$KEYSTORE" -storetype PKCS12 -alias "$ALIAS" -keyalg RSA -keysize 4096 \
  -validity 36500 -dname "CN=Edgard in Kimeria, O=jlogicsoftware" \
  -storepass:env KEY_PASSWORD -keypass:env KEY_PASSWORD
chmod 600 "$KEYSTORE"

# The key exists from here. Before the first release nothing depends on it, so after a failure delete the file and rerun.
trap 'echo "Failed after creating $KEYSTORE. Before the first release it is always safe to delete that file and run this script again: the secrets are overwritten." >&2' ERR

# gh reads each secret value from stdin.
base64 < "$KEYSTORE" | tr -d '\n' | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$REPO"
printf '%s' "$KEY_PASSWORD" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$REPO"
printf '%s' "$KEY_PASSWORD" | gh secret set ANDROID_KEY_PASSWORD --repo "$REPO"
printf '%s' "$ALIAS" | gh secret set ANDROID_KEY_ALIAS --repo "$REPO"

# Same form as the release notes (apksigner): lowercase hex, no colons.
FINGERPRINT=$(keytool -list -v -keystore "$KEYSTORE" -alias "$ALIAS" -storepass:env KEY_PASSWORD \
  | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' | tr -d ':' | tr 'A-F' 'a-f')
unset KEY_PASSWORD
if [ -z "$FINGERPRINT" ]; then
  echo "Could not read the key's SHA-256 fingerprint from keytool." >&2
  exit 1
fi
trap - ERR

echo
echo "Secrets set on $REPO: ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD."
echo "Keystore: $KEYSTORE"
echo "SHA-256 fingerprint of the key (register it with the package name):"
echo "  $FINGERPRINT"
echo
echo "Back up $KEYSTORE and the password outside GitHub now. Losing either breaks updates for every installed copy."
