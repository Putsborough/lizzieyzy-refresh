# Vendored build inputs

These files make the Refresh edition rebuildable offline on the current workstation.
They are not new game logic.

| File | Origin | SHA-256 |
| --- | --- | --- |
| `lizzie-yzy2.5.3-shaded.jar` | Original LizzieYzy 2.5.3 shaded runtime from `E:\katago\lizzie-yzy2.5.3-shaded.jar` (31,952,506 bytes) | `59F9B8D0A35C373714F7AFCD56A8678E6A37C453FDCE6217D74CC7E2916D8327` |
| `flatlaf-3.8.1.jar` | https://repo1.maven.org/maven2/com/formdev/flatlaf/3.8.1/flatlaf-3.8.1.jar | `BC136F3918381DD9ED31771563494C2AEAC23FB1C05B5F639C06D7FAE8E23C57` |
| `ecj-3.38.0.jar` | https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.38.0/ecj-3.38.0.jar | `97C566B120009C203A2FC8B291F4A9ADBC171CF1CCB70F06F6B4E1828C00CE8E` |

`lizzie-yzy2.5.3-shaded.jar` is based on the same upstream 2.5.3 source snapshot.
It is redistributed here under the upstream GPL-3.0-only license (`LICENSE.txt`).
See https://github.com/yzyray/lizzieyzy and its dependency notices for the full
third-party attribution of that original distribution.

FlatLaf is Apache-2.0 (https://github.com/JFormDesigner/FlatLaf).
ECJ is EPL-2.0 (https://github.com/eclipse-jdt/eclipse.jdt.core).
