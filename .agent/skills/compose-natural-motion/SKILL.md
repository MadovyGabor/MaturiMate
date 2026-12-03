---
name: compose-natural-motion
description: Természetes, fizika-alapú animációk és mikro-interakciók Jetpack Compose és Compose Multiplatform felületekhez. Használd minden átmenet, lista-animáció, gombnyomás és állapotváltás implementálásakor.
---

# Természetes Mozgás és Animációk (Compose Multiplatform)

## 1. Alapvető Mozgásfilozófia
- **Az animáció funkció, nem dísz:** Minden mozgásnak az ok-okozati összefüggést kell mutatnia (honnan jött az elem, hova tűnt, mi változott). Kerüld az indokolatlan pattogást és a lassú, „lebegő” effekteket.
- **Feszes időzítések:** A mobil UI-nak azonnalinak kell érződnie:
  - Mikro-interakciók (gombnyomás, kapcsoló, ikonváltás): `100–180 ms`
  - Kártya kinyitása, dialógus, bottom sheet belépés: `200–300 ms`
  - Kilépő animációk mindig legyenek gyorsabbak, mint a belépők (~70%-a a belépési időnek).
- **Megszakíthatóság:** Soha ne blokkold a felhasználói interakciót animáció közben. A Compose `animate*AsState` és `Animatable` API-jai alapból megszakíthatók – ezeket részesítsd előnyben.

## 2. Fizika-alapú Rugók (Spring) és Easing
- **Interaktív elemekhez használj `spring()`-et `tween()` helyett:** A rugós fizika megőrzi a mozgás lendületét, ha a felhasználó félúton visszavonja a gesztust.
  - Gyors, pattanásmentes UI váltáshoz: `spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)`
  - Finom, élő visszajelzéshez (pl. like gomb, badge): `spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)`
- **Időalapú animációknál helyes Easing:**
  - Belépő elemeknél: `FastOutSlowInEasing` (gyorsan indul, finoman fékez le).
  - Kilépő elemeknél: `FastOutLinearInEasing` (gyorsan eltűnik az útból).
  - Soha ne használj `LinearEasing`-et UI elemek mozgatására (kivéve végtelen töltőcsíkokat / shimmer effektet).

## 3. Compose Teljesítmény és Konkrét Minták
- **Nulla Recomposition animáció közben:** Ha pozíciót (`translationX/Y`), méretet (`scaleX/Y`), forgatást vagy átlátszóságot (`alpha`) animálsz, **mindig** a `Modifier.graphicsLayer { ... }` blokkot használd a sima `Modifier.alpha()` vagy `Modifier.offset()` helyett, hogy csak a Draw fázis fusson újra.
- **Tartalomváltás:** Számok, szövegek vagy állapotok cseréjénél használj `AnimatedContent`-et finom `fadeIn() + slideInVertically { it / 4 }` kombinációval, ne teljes képernyő-villanást.
- **Lista elemek:** `LazyColumn` / `LazyRow` elemek újrarendezésénél mindig add meg a `key` paramétert és használd a `Modifier.animateItem()` módosítót.
- **Taktilis visszajelzés (Press state):** Interaktív kártyáknál és gomboknál használj finom lenyomási skálázást (`0.96f`–`0.98f` scale `graphicsLayer`-ben) a `MutableInteractionSource` + `collectIsPressedAsState()` segítségével, hogy fizikai érzete legyen az érintésnek.
