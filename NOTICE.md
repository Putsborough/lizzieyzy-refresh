# NOTICE · LizzieYzy Refresh

LizzieYzy Refresh is a UI-focused derivative of **LizzieYzy 2.5.3** by yzyray and
contributors, licensed under the GNU General Public License v3.0 only
(`GPL-3.0-only`). The original `LICENSE.txt` is kept unchanged in this project.

## Upstream

- Source: https://github.com/yzyray/lizzieyzy
- Fixed commit: `741c301495947608b0cebc36e9c123caf0c90901`
- Local reference snapshot: `E:\code\_templates\lizzieyzy\upstream` (kept unchanged)
- Upstream README and screenshots: `README_UPSTREAM.md`, `README_EN.md`, `README_KO.md`,
  `screenshot*.png`, `readme_cn.pdf`, `readme_en.pdf`

## Changes in this derivative

The Refresh edition keeps the original application, engine, board, SGF and analysis
code paths. It adds a visual layer (`featurecat.lizzie.ui.refresh`), a bundled
FlatLaf look-and-feel, a `Refresh` theme, window and hover motion, a refresh window
title, and changes the default theme fallback. The complete boundary is documented in
`docs/ui-refresh.md`.

## Bundled build-time/runtime components

| Component | Version | Source | License |
| --- | --- | --- | --- |
| LizzieYzy shaded baseline JAR | yzy2.5.3, local original installation | Original LizzieYzy distribution; build dependencies | GPL-3.0-only and dependency licenses included by upstream |
| FlatLaf | 3.8.1 | https://repo1.maven.org/maven2/com/formdev/flatlaf/3.8.1/flatlaf-3.8.1.jar | Apache-2.0 |
| Eclipse Compiler for Java (ECJ) | 3.38.0 | https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar | EPL-2.0 |

Checksums of the local vendor files are recorded in `vendor/README.md`. FlatLaf is
also declared in `pom.xml` for standard Maven builds. ECJ is only a build-time compiler
used on this workstation; it is not used at application runtime.

## Board-sync tool UI derivatives

- The native `readboard.exe` was rebuilt from the upstream open-source project
  https://github.com/yzyray/readboard (snapshot under `tools/readboard_upstream`).
  The modified WinForms UI source, build scripts and backups live in `tools/readboard_native`.
- The simplified Java board-sync jar remains the original `readboard-1.6.2-shaded.jar`
  distributed with LizzieYzy; its `boardsync` UI classes were patched from a local
  decompilation. Patched sources and the reproducible overlay script are under
  `tools/readboard_java_src`, and the rebuilt jar is embedded in
  `src/main/resources/assets/readboard_java`.
- OCR, socket/GTP-like protocol, config keys and gameplay semantics were kept unchanged;
  only these tools' Swing/WinForms presentation layers were reset.
