# Upstream snapshot — readboard

Pristine source snapshot of the native advanced board-sync tool, kept as the
reference baseline for the Jade / Studio UI reset in [`../readboard_native/`](../readboard_native/).

| | |
| --- | --- |
| Repository | <https://github.com/yzyray/readboard> |
| Branch | `main` |
| Snapshot commit | `f5b99bcebe1ae4dcadd687dc0716b9cc06d12e0b` — 2022-05-27, "update translation" |
| Downloaded | 2027-01-01 via `https://github.com/yzyray/readboard/archive/refs/heads/main.zip` |
| Installed build matched | `E:\katago\readboard\readboard.exe` — PE timestamp 2022-04-30, protocol `version` = `220430`; its four `language_*.txt` are byte-identical to this snapshot's `readboard/language_*.txt` |

## What is in this folder

Everything from `readboard-main/readboard/` except:

* `bin/` (Visual Studio build output; empty/irrelevant)
* `readme.rtf`, `readme_en.rtf`, `readme_jp.rtf` (≈42 MB help documents, unchanged;
  the live copies remain in `E:\katago\readboard\` and are what the Help button opens)
* `lw.dll` (2.6 MB COM automation typelib used by the optional, hard-disabled `lw`
  code path; not needed by the refreshed build — `readboard_native/src/StubLw.cs`
  supplies compile-only members)

The top-level `readboard.sln` and `readme.md` are included. `.resx` files and the
original `.csproj` are preserved here only as upstream reference; the refreshed build
does not compile the old `.resx` icon resources or use `readboard.csproj` directly
(MSBuild 4.0 cannot compile the C# 7 code in `Form1.cs`; see
`../readboard_native/README.md` §2).

## Using it

No files in this folder were modified for the UI refresh — see
`../readboard_native/` for the patched copy, patch audit and build/verify scripts.

To diff the native tree against this pristine snapshot:

```powershell
# logic delta is limited to Form1.cs (10 lines), Form4.cs (1 line) and designer/new UI files
Compare-Object (Get-Content tools\readboard_upstream\readboard\Form1.cs) `
               (Get-Content tools\readboard_native\src\Form1.cs)
```

Upstream has no explicit LICENSE file in this snapshot; retain attribution to yzyray
when redistributing.
