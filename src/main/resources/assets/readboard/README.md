# readboard (native advanced board-sync tool) — Jade / Studio build

This folder stages the refreshed native `readboard.exe` and its four language files
inside the project resources. Before this change `src/main/resources/assets/readboard/`
did not exist (only `readboard_java/` was present).

| File | SHA-256 | Notes |
| --- | --- | --- |
| `readboard.exe` | `2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F` | Jade / Studio reset build: .NET Framework 4.0 x86 WinForms, 386,048 bytes, reproducible (`/deterministic+`). Icon + requireAdministrator/dpiAware manifest embedded. |
| `language_cn.txt` | `BAD28BF2417FC5F67AAC74806FBF8B4ECCBFEBC779A7C8477AF049E8995CEB3D` | upstream text + 9 appended UI keys |
| `language_en.txt` | `61B49FDA79CE6243D721FB0C70F072AC90D782C9413893483424068B71105D90` | upstream text + 9 appended UI keys |
| `language_jp.txt` | `2B44FA8FDDC134E607CDC4092A61C9E2167DCF7770092D87C7619F0FAFAA0D23` | upstream text + 9 appended UI keys |
| `language_kr.txt` | `94E587C0AF786388C5B2191C42F1BD79AE054C1B62F8036E710214475E5A5968` | upstream text + 9 appended UI keys |

## Source, build and full notes

* Patched source + build/install/verification scripts:
  [`tools/readboard_native/`](../../../../../tools/readboard_native/README.md)
* Pristine upstream snapshot:
  [`tools/readboard_upstream/`](../../../../../tools/readboard_upstream/UPSTREAM_SNAPSHOT.md)
* Before/after screenshots: [`docs/screenshots/readboard-native/`](../../../../../docs/screenshots/readboard-native/README.md)

## Deploying

The native readboard is resolved from the working directory by `ReadBoard.java`
(`readboard\readboard.exe`), so the deployed folder `E:\katago\readboard\` carries
the exe + language files alongside unchanged support files (OpenCvSharp DLLs and
`dll\x86\OpenCvSharpExtern.dll`, `MouseKeyboardActivityMonitor.dll`, `readboard.bat`,
`readboard.exe.manifest`, `readme*.rtf`, `config_readboard*.txt`).

Copy the files from this folder into the existing `readboard` directory in the
distribution and keep the support files there. On the build host this was performed by
`tools\readboard_native\install.ps1`, which backs up the previous exe/languages/configs
first. This asset folder is not required at runtime if the live install is already
updated; it exists so the refreshed native tool is versioned with the project.
