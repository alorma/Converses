# UI Expressive · Fase 4 (detall de la persona, 14b) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redibuixar el detall de la persona (14b) amb el tema expressiu: fons de la persona, avatar gran, nom en display
ample, «Nova entrada» + galeta «Nova tasca», tres rajoles de recompte que fan de filtre, dades en una línia i cronologia en
bombolles.

**Architecture:** Les peces visuals noves (rajoles, bombolla, pastilla de canal, línia de dades i el tema de persona)
van a `designsystem.expressive`, on hi ha els opt-ins. `PersonDetailScreen` les compon amb el `PersonDetailUiState`
actual. Cap canvi de ViewModel, de Room ni de dades: el filtre per «Qui» continua sent `onKindToggled`.

**Tech Stack:** Kotlin, Compose, Material 3 1.6.0-alpha01 (Expressive: `ToggleButton`, `ButtonGroupDefaults`,
`MaterialShapes`), JUnit JVM, screenshot tests.

**Spec:** `docs/superpowers/specs/2026-11-27-expressive-ui-design.md` (fase 4); valors a
`docs/superpowers/specs/expressive-ui/INSTRUCCIONS.md` §6 «14b · Detall de la persona» i `pantalles.html` (tauler 14b).
Fases anteriors: `docs/superpowers/plans/2026-11-28-expressive-ui-fase-{2,3}.md`.

## Global Constraints

- Branca `expressive-ui`, sense feature flag. Components M3 sempre que existeixin; si cal fer-ne un de zero, **avisar
  Bernat abans**. Tots els `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` i `MaterialShapes` només a `:designsystem`.
- Textos a `strings.xml` en `values/` (en), `values-ca/` i `values-es/`.
- `app/schemas`, `PersonDetailViewModel.kt` i `ConversesRepository` no canvien.
- Persones protegides: el detall només es compon després de desbloquejar (`PersonLockedRoute` no canvia); el
  `SecureWindow` de `PersonDetailRoute` es queda tal com és.
- Colors: el fons és `rememberPersonPalette(person.color).detailBackground` (amb «Color de la persona» apagat o sense
  color, el neutre). La família primary del tema és `person.color.primaryFixed(personColor, ink = LocalInkFixed.current)`
  aplicada amb `withPrimaryFixed()`, perquè una persona sense color amb color dinàmic no surti crema.
- Mides (proposta): avatar 200 dp amb inicials en display de 64 sp; overline `@ÀLIES · DES DE {MES}`; nom display 44 sp
  (`WideTitle`, `maxLines = 2`, autoSize 28–44 sp) en `palette.accent`; pastilles de canal de 36 dp; «Nova entrada» de
  64 dp en `onPrimaryFixedVariant` amb text `primaryFixed`; galeta `Cookie9Sided` de 64 dp per a «Nova tasca»;
  número de les rajoles en display de 30 sp; bombolles amb text de 17 sp, 36 dp de marge al costat contrari, radis
  persona 32/32/32/10 (`topStart/topEnd/bottomEnd/bottomStart`), jo 32/32/10/32, apunt 24 amb vora de 2 dp.

## Decisions preses

Bernat (2026-11-28):
1. Les tres rajoles de recompte (Jo, {nom}, Apunts) **fan de filtre** per «Qui» i substitueixen els xips.
2. La galeta «Nova tasca» surt sempre; sense Pro porta el punt PRO i obre el paywall (`onNewTask` ja ho fa).
3. L'avatar de 200 dp fa servir **la forma de la persona** (`person.shape`), no Clover4Leaf sempre.
4. «Nova entrada» va a la capçalera i, quan la fila d'accions surt de pantalla en fer scroll, apareix un `ShapeFab` amb
   `edit` (mateix `onNewEntry`), que desapareix en tornar-hi.

Proposades en aquest pla (la proposta no en diu res):
5. Top bar fixa (transparent sobre el fons de la persona): enrere (no al panell), `edit` (edita la persona) i
   `more_vert` amb Exporta i Arxiva/Desarxiva. El botó dividit «Nota ▾» desapareix.
6. Ordre del contingut: capçalera, accions, rajoles, dades, tasques (com avui: amb Pro sempre, sense només si en té),
   cronologia.
7. Rajoles: contenidor `Expressive.colors.background` (sobre el fons pastel es llegeix «blanc», al fosc és fosc). Marcada
   (inclosa al filtre): aquest fons i el número en `palette.accent`. Desmarcada: transparent amb vora d'1 dp
   `outlineVariant` i el text en `onSurfaceVariant`. Amb 0 entrades en total no surten (surt l'entrada fantasma).
8. Les pastilles de canal fan servir el mateix contenidor que les rajoles; no són clicables.
9. Dades: una línia amb els valors separats per « · », el primer en negreta, `maxLines = 1` amb «…». Tocar-la la desplega:
   una fila per dada amb l'etiqueta (en `onSurfaceVariant`) i el valor. Amb una sola dada curta no és clicable si cap
   sencera (com `CollapsibleFacts`). Sense dades, el `DashedHintRow` actual.
10. Dies de la cronologia: el `GroupHeader` del llistat, amb el nombre d'entrades del dia i `dayLabel`.
11. Tocar una bombolla obre el full d'accions actual (la fase 5 el substituirà per 14c). El `more_vert` de cada entrada
    desapareix.
12. Pantalla gran amb dues columnes (panell ≥ 600 dp): a l'esquerra (360 dp) capçalera amb l'avatar de 120 dp, accions,
    rajoles, dades i tasques; a la dreta la cronologia. Sense FAB. No es poleix més.
13. Els fulls oberts des del detall (nova entrada, accions, tasques) hereten el tema expressiu de la persona; es redissenyen
    a les fases 5 i 6.
14. Analítica: res de nou. Les accions ja es fan servir (`EntrySheetOpened`, `KindFilterToggled`, `EntryMenuOpened`).
    Release notes: no (branca de prova).

## Review Focus

1. **Nom llarg o lletra al 200 %:** el nom passa a dues línies i es redueix fins a 28 sp sense tallar-se a mitja lletra; les
   rajoles creixen en alçada i no es trepitgen. → captura `personDetailExpressiveHugeFont` (tasca 4).
2. **Totes les rajoles desmarcades:** la cronologia queda buida amb l'`EmptyState` actual i les rajoles continuen visibles
   per tornar-les a marcar. → captura `personDetailFilteredEmpty` regenerada (tasca 4).
3. **Persona sense color o «Color de la persona» apagat, clar i fosc i amb color dinàmic:** fons, nom i «Nova entrada»
   llegibles (no crema amb dinàmic). → test de `personPrimaryFixed` (tasca 1) i captura `personDetailExpressiveNeutralDark`
   (tasca 4).
4. **FAB en fer scroll:** apareix quan la fila d'accions ja no es veu, desapareix en tornar-hi, i no surt mai a dues
   columnes ni tapa la snackbar de «Desfés». → comprovació a l'emulador (tasca 4).
5. **TalkBack:** cada rajola llegeix «Jo, 9 entrades, marcat»; cada bombolla llegeix el que llegia `EntryCard`
   (`R.string.entry_description`) i és un botó; la galeta diu «Nova tasca» (i «Pro» sense Pro). → semàntica a les
   tasques 2 i 3, comprovació a l'emulador (tasca 4).

---

### Task 1: Tema de persona expressiu i avatar gran

**Files:**
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/ExpressiveTheme.kt` (proveir `LocalInkFixed`)
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/FixedColors.kt`
- Create: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/PersonExpressiveTheme.kt`
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/components/Avatar.kt`
- Test: `designsystem/src/test/java/com/alorma/contactnotes/designsystem/expressive/PersonPrimaryFixedTest.kt`

**Interfaces:**
- Produces:
  - `val LocalInkFixed: ProvidableCompositionLocal<FixedColors>` (per defecte `InkFixed`); `ExpressiveTheme` el proveeix
    amb `dynamic?.ink ?: InkFixed`.
  - `fun personPrimaryFixed(color: AvatarColor?, personColor: Boolean, ink: FixedColors): FixedColors` (pura; delega a
    `primaryFixed`).
  - `@Composable fun PersonExpressiveTheme(color: AvatarColor?, content: @Composable () -> Unit)`: `ExpressiveTheme` i,
    a dins, `MaterialExpressiveTheme` amb `colorScheme.withPrimaryFixed(personPrimaryFixed(color, LocalPersonColorTheme.current, LocalInkFixed.current))`.
  - `Avatar(..., initialsStyle: TextStyle? = null)`: si no és nul, substitueix la mida i el pes de les inicials.

- [ ] **Step 1: Test** `PersonPrimaryFixedTest`: `personPrimaryFixed(AvatarColor.Mint, true, InkFixed) == AvatarColor.Mint.primaryFixed()`;
  `personPrimaryFixed(null, true, ink)` i `personPrimaryFixed(AvatarColor.Mint, false, ink)` retornen `ink` (amb un `ink`
  de prova diferent d'`InkFixed`).
- [ ] **Step 2:** `./gradlew :designsystem:testDebugUnitTest --tests '*PersonPrimaryFixedTest'` → FAIL (no existeix).
- [ ] **Step 3:** Implementar les quatre peces de l'Interfaces. Preview `PersonExpressiveThemePreview` (Mint i sense color,
  clar i fosc) a `ExpressivePreviews.kt` amb un `Avatar` de 200 dp i `initialsStyle = ExpressiveType.display(64.sp)`.
- [ ] **Step 4:** el mateix test → PASS; `./gradlew ktlintCheck`.
- [ ] **Step 5:** Commit «Add the expressive person theme and large avatar initials».

### Task 2: Rajoles de recompte, pastilla de canal i línia de dades

**Files:**
- Create: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/PersonDetailParts.kt`
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/ExpressivePreviews.kt`

**Interfaces:**
- Produces:
  - `data class CountTile(val label: String, val count: Int, val checked: Boolean, val description: String)`
  - `@Composable fun CountTiles(tiles: List<CountTile>, onToggle: (index: Int) -> Unit, accent: Color, modifier: Modifier = Modifier)`:
    una `Row` de `ToggleButton` d'M3 connectats (`ButtonGroupDefaults.connectedLeadingButtonShapes()`, `…Middle…`,
    `…Trailing…`, separació `ButtonGroupDefaults.ConnectedSpaceBetween`), pes 1 cada una, alçada mínima 88 dp. A dins, el
    número (`ExpressiveType.display(30.sp)`) i l'etiqueta. Colors segons la decisió 7. Semàntica: `description`
    (p. ex. «Jo, 9 entrades») i l'estat marcat del `ToggleButton`.
  - `@Composable fun ChannelPill(label: String, icon: ImageVector, modifier: Modifier = Modifier)`: `Surface` de 36 dp,
    `CircleShape`, icona de 18 dp + text `labelLarge`, contenidor `Expressive.colors.background`.
  - `data class FactLine(val label: String, val value: String)`
  - `@Composable fun FactsLine(facts: List<FactLine>, expanded: Boolean, onToggle: () -> Unit, toggleDescription: String, modifier: Modifier = Modifier)`:
    decisió 9. Plegada: un sol `Text` amb `AnnotatedString` (primer valor en `FontWeight.Bold`). Desplegada: una fila per
    dada. Clicable (`toggleable` amb `toggleDescription`) només si hi ha més d'una dada o el text no hi cap.

- [ ] **Step 1:** Implementar les tres peces. Abans d'escriure `CountTiles`, comprovar al jar de material3 1.6.0-alpha01
  que `ToggleButton` i `ButtonGroupDefaults.connected*ButtonShapes()` existeixen; si no, aturar-se i avisar.
- [ ] **Step 2:** Previews `CountTilesPreview` (tres marcades; una desmarcada; números de 3 xifres), `ChannelPillPreview` i
  `FactsLinePreview` (plegada, desplegada, una sola dada), clar i fosc, a `ExpressivePreviews.kt`.
- [ ] **Step 3:** `./gradlew :designsystem:compileDebugKotlin ktlintCheck` → BUILD SUCCESSFUL.
- [ ] **Step 4:** Commit «Add expressive count tiles, channel pills and the facts line».

### Task 3: Bombolla de la cronologia

**Files:**
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/PersonDetailParts.kt`
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/ExpressivePreviews.kt`

**Interfaces:**
- Produces:
  - `enum class BubbleStyle { Person, Me, Note }`
  - `@Composable fun TimelineBubble(style: BubbleStyle, overline: String, text: String, onClick: () -> Unit, description: String, palette: PersonPalette, modifier: Modifier = Modifier)`:
    `Card(onClick)` d'M3. Person: `palette.surface`, a l'esquerra, `padding(end = 36.dp)`, radis 32/32/32/10. Me:
    `colorScheme.primary` amb text `onPrimary`, a la dreta, `padding(start = 36.dp)`, radis 32/32/10/32. Note: sense fons,
    vora de 2 dp `palette.avatar`, radi 24, amplada sencera. Dins: overline (`ExpressiveType.overline`, en `palette.accent`
    a Person i Note, `onPrimary` a Me) i el text en `ExpressiveType.body` de 17 sp. `clearAndSetSemantics` amb
    `description` i `role = Role.Button`. Marge intern 18 dp horitzontal i 14 dp vertical.

- [ ] **Step 1:** Implementar `TimelineBubble`. Preview `TimelineBubblesPreview` amb les tres, un text llarg de 5 línies,
  clar i fosc, Mint i neutre.
- [ ] **Step 2:** `./gradlew :designsystem:compileDebugKotlin ktlintCheck` → BUILD SUCCESSFUL.
- [ ] **Step 3:** Commit «Add the expressive timeline bubble».

### Task 4: Detall de la persona amb el tema expressiu

**Files:**
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/person/PersonDetailScreen.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/person/PersonDetailPreviews.kt`
- Modify: `app/src/main/res/values{,-ca,-es}/strings.xml`
- Modify: `app/src/screenshotTest/kotlin/com/alorma/contactnotes/ScreensScreenshotTests.kt`

**Interfaces:**
- Consumes: tasques 1–3 (`PersonExpressiveTheme`, `Avatar(initialsStyle)`, `CountTiles`, `ChannelPill`, `FactsLine`,
  `TimelineBubble`), i del sistema de disseny `ShapeButton`, `ShapeFab`, `GroupHeader`, `WideTitle`, `ExpressiveShapes`,
  `rememberPersonPalette`, `ProBadge`.
- Produces: la mateixa signatura pública de `PersonDetailRoute` i `PersonDetailScreen` (sense `menuExpanded` si deixa de
  caldre fora; els previews i les captures s'hi adapten).

- [ ] **Step 1:** A `PersonDetailRoute`, `PersonTheme(person.color)` → `PersonExpressiveTheme(person.color)`.
- [ ] **Step 2:** `PersonDetailScreen`: `Scaffold(containerColor = palette.detailBackground)`; top bar de la decisió 5 amb
  `TopAppBar` d'M3 transparent (menú amb `DropdownMenu` + `ConversesMenuItem`: Exporta, Arxiva/Desarxiva); treure
  `NoteSplitButton`, `WideHeader`, `Header`, `ChannelRow`, `EntryCard` i els xips de «Qui».
- [ ] **Step 3:** Capçalera: `Avatar` 200 dp centrat (`person.shape`, `person.color`, `initialsStyle = ExpressiveType.display(64.sp)`),
  overline `@ÀLIES · DES DE {MES}` (`R.string.person_since`, en majúscules; sense àlies, només «DES DE …»), `WideTitle` del
  nom i una `FlowRow` de `ChannelPill` amb `state.channels` (8 dp entre pastilles).
- [ ] **Step 4:** Fila d'accions (`key = "actions"`): `Button` d'M3 de 64 dp, `weight(1f)`, `CircleShape`, icona `edit` +
  `R.string.new_entry`, colors del Global Constraints; i `ShapeButton(Cookie9Sided, 64.dp, containerColor = primaryFixed,
  contentColor = onPrimaryFixed, icon = Flag, contentDescription = R.string.task_new)` amb `ProBadge` superposat a dalt a
  la dreta si `!isPro` (la descripció passa a «Nova tasca, Pro»: string nova `task_new_pro`).
- [ ] **Step 5:** Rajoles amb `EntryKind.entries`: etiqueta `whoFilterLabel(kind, firstName)`, `count = state.countOf(kind)`,
  `checked = kind in state.selectedKinds`, descripció amb el plural nou `who_count_description` («%1$s, %2$d entrada/es»);
  `onToggle` → `onKindToggled`. Dades amb `FactsLine` (o `DashedHintRow` si no n'hi ha) i `TasksSection` com avui.
- [ ] **Step 6:** Cronologia: `TimelineItem.Day` porta `count` (entrades del dia) i es dibuixa amb `GroupHeader(dayLabel(date), count, pluralStringResource(R.plurals.entry_count, …))`;
  cada entrada amb `TimelineBubble` (`HEARD` → Person, `SAID` → Me, `HAPPENED` → Note), overline
  `QUI · HORA · CANAL` en majúscules i `description` = `R.string.entry_description` com feia `EntryCard`;
  `onClick` → `onEntryMenu(entry)`. 8 dp entre bombolles. `GhostEntry` i `EmptyState` com avui.
- [ ] **Step 7:** FAB: `val listState = rememberLazyListState()`; `showFab` = `derivedStateOf` (cap element visible amb
  `key == "actions"` i el primer visible és posterior); `floatingActionButton = { AnimatedVisibility(showFab && !twoColumns) { ShapeFab(Icons.Rounded.Edit, stringResource(R.string.new_entry), onNewEntry) } }`
  (amb `rememberReduceMotion()` sense animació).
- [ ] **Step 8:** Dues columnes (decisió 12): la mateixa capçalera amb avatar de 120 dp i nom fins a 34 sp a la columna
  esquerra de 360 dp (desplaçable), cronologia a la dreta.
- [ ] **Step 9:** Strings en/ca/es: `task_new_pro` («New task, Pro» / «Nova tasca, Pro» / «Nueva tarea, Pro») i el plural
  `who_count_description` («%1$s, %2$d entry|entries» / «%1$s, %2$d entrada|entrades» / «%1$s, %2$d entrada|entradas»).
- [ ] **Step 10:** Previews i captures: adaptar les `personDetail*` existents i afegir `personDetailExpressiveHugeFont`
  (`fontScale = 2f`, nom llarg) i `personDetailExpressiveNeutralDark` (sense color, fosc). No regenerar les referències
  en local: es fa amb l'etiqueta `update-screenshots` al PR.
- [ ] **Step 11:** `./gradlew ktlintCheck testDebugUnitTest :app:assembleDebug` → BUILD SUCCESSFUL.
- [ ] **Step 12:** Emulador `converses_37_2` (mai el 5554): instal·lar el debug, dades de mostra, i comprovar en clar i fosc
  els punts 1, 2, 4 i 5 de Review Focus, una persona amb Pro i una sense, i una pantalla gran (dues columnes) a
  l'emulador de tauleta o redimensionant. Captures al ledger `.superpowers/sdd/2026-11-28-expressive-ui-fase-4/`.
- [ ] **Step 13:** Commit «Redraw the person detail with the expressive theme».
