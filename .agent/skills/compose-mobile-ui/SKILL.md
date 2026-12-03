---
name: compose-mobile-ui
description: Compose Multiplatform (KMP) mobil UI tervezési elvek, ergonómia, tipográfia, színhierarchia és komponens-architektúra. Használd minden UI képernyő, komponens vagy téma építésekor és módosításakor.
---

# Compose Multiplatform Mobil UI Elvek

## 1. Elrendezés és Ergonómia
- **Hüvelykujj-zóna (Thumb Zone):** Az elsődleges műveleteket (CTA gombok, navigáció, szűrők) a képernyő alsó harmadába helyezd. A felső sávba csak címek és ritkán használt másodlagos ikonok kerüljenek.
- **Érintési felületek (Touch Targets):** Minden kattintható elemnek (ikon gomboknak is!) legalább `48.dp x 48.dp` méretűnek kell lennie (`Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)`).
- **8dp-s rácsrendszer:** Minden `padding`, `Arrangement.spacedBy` és margó a `4.dp` vagy `8.dp` többszöröse legyen (`4.dp`, `8.dp`, `12.dp`, `16.dp`, `24.dp`, `32.dp`).
- **Edge-to-Edge támogatás:** Mindig kezeld a rendszer-sávokat (`WindowInsets.statusBars`, `WindowInsets.navigationBars`, `imePadding()`), hogy a tartalom ne csússzon a notch vagy a billentyűzet alá.

## 2. Vizuális Hierarchia és Tisztaság
- **Kerüld a „kártya a kártyában” (card-ception) mintát:** Ne tegyél minden listaelemet árnyékos `Card`-ba. Használj tiszta térközöket, finom elválasztókat (`HorizontalDivider`) vagy enyhe háttértónus-váltást (`surfaceContainerLow` vs `surfaceContainer`).
- **Színhasználat:** Kövesd a Material 3 szemantikus tokenjeit (`MaterialTheme.colorScheme`). Soha ne használj hardkódolt `Color(0xFF...)` értékeket a komponenseken belül. Az akcentusszín (`primary`) csak a legfontosabb műveleteken jelenjen meg (max. a felület 10%-án).
- **Tipográfiai kontraszt:** Használj határozott méret- és súlykülönbségeket (`headlineMedium` / `titleLarge` a címeknek, `bodyLarge` a fő szövegnek, `labelMedium` a metaadatoknak). Soha ne tegyél hosszú szöveget sűrűn egymás mellé – hagyj levegőt.

## 3. Compose Multiplatform Best Practices
- **Állapotkiemelés (State Hoisting):** A képernyők legyenek két részre bontva: `ScreenRoute` (ViewModel / state gyűjtés) és `ScreenContent` (tiszta, állapotmentes UI függvény, ami könnyen előnézhető).
- **Többplatformos kompatibilitás:** Kerüld az Android-specifikus API-kat a `commonMain` UI kódban (pl. `Context`, Android `Toast` helyett használj Compose `SnackbarHost`-ot).
