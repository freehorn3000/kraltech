# Download signing key

`download.keystore` signs the APKs that the `android-release` workflow attaches to the
public `android-latest` release, so a download link works without adding any repository
secret.

- alias: `zedsecure`
- store and key password: `zedsecure-download-2026`
- type: PKCS12, RSA 4096, valid for 30 years

This key is **public on purpose**: it exists only so the download build is signed and
installable. Anyone who can read this repository could sign an APK that updates itself
over the downloaded app, so do not ship this build through Google Play or treat it as a
secure distribution channel.

To sign with a private key instead, add `PLAY_KEYSTORE_BASE64`, `PLAY_KEYSTORE_PASSWORD`,
`PLAY_KEY_ALIAS` and `PLAY_KEY_PASSWORD` (or the `KEYSTORE_*` equivalents) under
Settings -> Secrets -> Actions. Those secrets take priority over this key. Switching keys
changes the APK signature, so people must uninstall the downloaded app before installing
the newly signed one.
