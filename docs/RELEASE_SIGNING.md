# PhoneXray release signing

The debug APK is only for testing. A Myket submission must use a production release APK signed with the app owner's private key.

## Security rules

- Never commit the keystore (`.jks` / `.keystore`) or any password to this repository.
- Keep at least two secure backups of the keystore in locations you control.
- Do not send the keystore or its passwords in ChatGPT, Telegram, issues, or pull requests.
- Losing the keystore can prevent updates signed with the same application ID from being accepted as updates.
- The release workflow is manual and only uploads an APK after Android's `apksigner` verifies its signature.

## 1. Create a signing key on your own computer

Install JDK 17, then run:

```bash
keytool -genkeypair -v \
  -keystore phonexray-release.jks \
  -alias phonexray \
  -keyalg RSA -keysize 4096 -validity 10000
```

Choose strong, unique passwords and store them in a password manager. The keystore file should remain outside the repository.

## 2. Add GitHub Actions repository secrets

In the private GitHub repository, open **Settings → Secrets and variables → Actions → New repository secret**.

Create these four secrets:

| Secret name | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Base64 encoding of the complete `.jks` file |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | The alias used when creating the key (for example `phonexray`) |
| `RELEASE_KEY_PASSWORD` | Password for that key |

On Linux, encode the file without line breaks:

```bash
base64 -w 0 phonexray-release.jks
```

On Windows PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("phonexray-release.jks"))
```

Paste the resulting Base64 string only into the GitHub secret value field. Do not paste it into source files or chat.

## 3. Run the signed release workflow

After all four secrets exist:

1. Open the repository's **Actions** tab.
2. Select **Signed Android Release**.
3. Choose **Run workflow** on the default branch.
4. Wait for unit tests, Android Lint, release assembly and signature verification.
5. Download the `PhoneXray-signed-release-apk` artifact only if the workflow succeeds.

The workflow writes the decoded keystore to the temporary GitHub runner directory, restricts its file permissions, and does not upload it as an artifact.

## 4. Before Myket submission

- Test the signed APK on physical Android devices.
- Verify application ID `com.sepehrirl.phonexray`, version code and version name.
- Confirm the APK installs cleanly and can be updated by a later APK signed with the same key.
- Capture genuine screenshots from the final signed build.
- Complete the Myket developer listing and privacy disclosures.

The repository does not contain a signing key yet. Until the four secrets are configured by the repository owner, a signed release cannot be built. Do not treat the debug APK or an unsigned release APK as a store-ready package.
