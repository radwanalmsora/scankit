# Publishing checklist (Maven Central)

Do these in order. Do not publish before every box is checked.

## 1. Verify the code (required)

- [ ] Push the project to `https://github.com/radwanalmsora/scankit` (or change the URLs in
      `scankit/build.gradle.kts` to your real repository).
- [ ] The **CI** workflow is green on GitHub (both jobs: build + unit tests).
- [ ] Test on a **real Android phone**: permission prompt, preview, QR scan, EAN-13 scan, torch,
      rotate the phone, leave and re-enter the screen.
- [ ] Test on a **real iPhone** (the simulator has no camera): same checks, with
      `NSCameraUsageDescription` in Info.plist.

## 2. Central Portal account and namespace

- [ ] Sign in at https://central.sonatype.com with GitHub.
- [ ] Namespace `io.github.radwanalmsora` is shown as **Verified** (screenshot shows it is).
- [ ] Generate a **user token** (Account → Generate User Token). This is the username/password used
      for publishing, not your login.

## 3. Signing key (GPG)

```
gpg --full-generate-key
gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
gpg --export-secret-keys --armor <KEY_ID>      # prints the private key block
```

## 4. GitHub secrets (Settings → Secrets and variables → Actions)

| Secret | Value |
|---|---|
| `MAVEN_CENTRAL_USERNAME` | Central Portal token username |
| `MAVEN_CENTRAL_PASSWORD` | Central Portal token password |
| `SIGNING_IN_MEMORY_KEY` | the full armored private key block |
| `SIGNING_IN_MEMORY_KEY_PASSWORD` | the key passphrase |

## 5. Upload

- [ ] Edit the version in `scankit/build.gradle.kts` (`libraryVersion`) and `CHANGELOG.md`.
- [ ] GitHub → Actions → **Release to Maven Central** → Run workflow.
- [ ] Open https://central.sonatype.com/publishing/deployments, check the deployment is **Validated**,
      then press **Publish**. A published version can never be changed or deleted.
- [ ] After 10–30 minutes the library is available at
      https://central.sonatype.com/artifact/io.github.radwanalmsora/scankit

## Things to edit before the first release

- Developer name / URL in the POM (`scankit/build.gradle.kts`)
- Repository URLs in the POM if your repository is not `radwanalmsora/scankit`
