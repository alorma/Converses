# UI Expressive · Fase 6 (nota ràpida, 14d) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Redissenyar `EntryForm` segons 14d (selector Qui amb tres formes de 92 dp, camp de 22 sp, xips On de 44 dp i
una fila fixa a baix amb la píndola «Quan» i la galeta «Desa») i aplicar-lo a la nota ràpida, «Nova entrada» i «Edita
entrada».

**Architecture:** Les peces visuals noves van a `designsystem.expressive` (`EntryFormParts.kt`). `EntryForm` deixa de
pintar «Quan» i passa a pintar només Qui, text i On; una peça nova, `EntrySaveRow`, porta «Quan» + «Desa» i cada pantalla
la posa fora del que fa scroll, per sobre del teclat. La nota ràpida passa de `PersonTheme` a `PersonExpressiveTheme` amb
capçalera pròpia. Cap ViewModel ni dada canvia.

**Tech Stack:** Kotlin, Compose, Material 3 1.6.0-alpha01 (Expressive), `graphics-shapes`, screenshot tests.

**Spec:** `docs/superpowers/specs/2026-11-27-expressive-ui-design.md` (fase 6); valors a
`docs/superpowers/specs/expressive-ui/INSTRUCCIONS.md` §6 «14d · Nota ràpida» i `pantalles.html` (tauler 14d).
Fase anterior: `docs/superpowers/plans/2026-11-28-expressive-ui-fase-5.md`.

## Global Constraints

- Branca `expressive-ui`, sense feature flag. Components M3 sempre que existeixin; si cal fer-ne un de zero, **avisar
  Bernat abans**. Tots els `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` i `MaterialShapes` només a `:designsystem`.
- Textos a `strings.xml` en `values/` (en), `values-ca/` i `values-es/`. En principi no cal cap text nou (es reaprofiten
  `save`, `save_to_timeline`, `save_changes`, `entry_who_title`, `entry_who_person`, `quick_with_whom`, `pick_person`,
  `create_first_person`, `quick_note`, `close`, `paste`).
- `app/schemas`, els ViewModels i `ConversesRepository` no canvien. Cap escriptura nova.
- `EntryForm` continua sent l'únic formulari d'entrada; `whoLabel(...)` continua sent l'única font de Jo / {nom} / Apunt.
- **El formulari de tasca (`TaskFormScreen`) no canvia:** fa servir `PersonPicker`, `FormTextField` i `SelectableChip`,
  que s'han de quedar com estan (si s'hi afegeixen paràmetres, amb els valors d'avui per defecte).
- Persones protegides: la nota ràpida només mostra la persona quan és a `state.selected` (ja desbloquejada); `SecureWhile`
  i `PendingPersonUnlock` no es toquen.
- Scaffold, sense `windowInsetsPadding` manual: `padding` del Scaffold → `consumeWindowInsets` → `imePadding`.
- Colors (proposta, mode clar; al fosc, els rols equivalents de `Expressive.colors` i la paleta):
  - fons: `rememberPersonPalette(color).detailBackground` si hi ha persona; si no, `Expressive.colors.background`;
  - camp de text: `Expressive.colors.background` (el «blanc» de 14d, com les rajoles de 14b), radi 32, mín. 150 dp,
    text 22 sp pes 500, interlineat 1,35;
  - neutre (tancar, Apunt, xips sense triar, «Quan», enganxar): `Expressive.colors.neutral` amb tinta `Expressive.colors.ink`;
  - «Desa» i el «Nova entrada» de 14b, iguals: `scheme.onPrimaryFixedVariant` de fons i `scheme.primaryFixed` de contingut.

## Decisions preses

Bernat (2026-11-28):
1. **«Desa» a baix, com 14d:** fila fixa amb la píndola «Quan» (72 dp, `weight(1f)`) i la galeta «Desa» de 96 dp. Es treu
   «Desa» de la barra de dalt de la nota ràpida i «Quan» deixa de ser una secció del formulari.
2. **Sense persona triada**, la forma del mig del selector Qui és un `Clover4Leaf` en neutre amb `person_add` i l'etiqueta
   «Persona»; tocar-la obre el selector de persones (com fa ara el xip).
3. **«Nova entrada» i «Edita entrada»** fan servir el mateix formulari i la mateixa fila de baix; la capçalera del full
   (avatar, títol, tancar) es queda.

Proposades en aquest pla:
4. **Selector Qui** (de 14d): Jo = `Circle` en tinta amb `person` (ple, 36 dp); la persona = `Clover4Leaf` en
   `palette.avatar` amb les inicials en display de 26 sp en `palette.accent`; Apunt = `Cookie9Sided` en neutre amb
   `edit_note`. Els colors **no** canvien en triar: la triada té l'etiqueta en pes 800 i tinta i una barreta de 24×4 dp
   (radi 2, tinta) a sota; les altres, pes 600 en `inkSecondary` i un espai de 4 dp. Etiquetes de 15 sp, màxim 2 línies,
   centrades.
5. **Morph en triar:** la forma que passa a triada fa un pols cap al cercle i torna (anada i tornada amb el
   `fastSpatialSpec` del tema). Jo, que ja és un cercle, fa el pols cap a `Cookie9Sided`. En prémer, com tots els botons
   amb forma, morph cap al cercle mentre es manté premut. Amb «Elimina animacions», res.
6. **Desa:** la galeta diu sempre «Desa» (`save`) amb `check` de 32 dp a sobre (14 sp, pes 800). La descripció accessible
   és `save` a la nota ràpida, `save_to_timeline` a «Nova entrada» i `save_changes` a «Edita entrada». Desactivada mentre
   no es pot desar (`canSave`, i a la nota ràpida també sense persona): colors desactivats d'M3, sense morph.
7. **Capçalera de la nota ràpida** (fixa, a `topBar`): `TopAppBar` transparent amb el botó de tancar (cercle neutre de
   48 dp, `close`) i, a sota, «Nota ràpida» amb `WideTitle(maxSize = 38.sp, minSize = 28.sp, maxLines = 1)` amb marges de
   20 dp. Ni títols de secció «Qui» ni «On» visibles (14d no en té): `entry_who_title` passa a ser el nom del grup de
   ràdios per a TalkBack.
8. **Fila «AMB QUI»** nova (`WithWhomRow`, només a la nota ràpida; `PersonPicker` es queda per a les tasques): 64 dp,
   radi 32, `palette.surface` (sense persona, neutre), `Avatar` de 48 dp amb la forma i el color de la persona (sense
   persona, cercle `Expressive.colors.background` amb `person_add`), overline «AMB QUI» en `palette.accent` (sense persona,
   `inkSecondary`), el nom a 17 sp pes 800 (o `pick_person` / `create_first_person` en `inkSecondary`) i `unfold_more` en
   `inkSecondary`.
9. **On:** xips de 44 dp, radi 16, 15 sp; triat en tinta amb `check` (pes 800, contingut `Expressive.colors.background`),
   sense triar en neutre (pes 600), sense vora. `CustomChannelCard` (canals propis, Pro) no canvia.
10. **Quan:** píndola de 72 dp, radi 36, neutre, amb `schedule` de 24 dp, el títol a 17 sp pes 800 i el subtítol a 13 sp
    en `inkSecondary` (els textos d'avui de `WhenChoice.display`). Obre els mateixos fulls d'avui.
11. **Enganxa:** botó rodó de 44 dp en neutre amb `content_paste` de 20 dp, a baix a la dreta dins del camp (només si hi ha
    text al porta-retalls, com ara).

## Review Focus

1. **Teclat obert** (sobretot en un mòbil petit o amb text al 200 %): la fila «Quan» + «Desa» queda just per sobre del
   teclat i el que hi ha a sobre fa scroll; res queda tapat ni tallat.
2. **Text al 200 % en 360 dp d'amplada:** tres formes de 92 dp no hi caben amb marges; les formes s'han d'encongir
   (amplada `weight(1f)`, mida `min(92.dp, amplada)`) i els noms llargs («Maximilià») fan dues línies, no es tallen.
   La píndola «Quan» amb «Dijous 27 de nov. · 16:20» pot fer dues línies; «Desa» no es mou de 96 dp.
3. **Persona protegida a la nota ràpida:** mentre és `pending` (no desbloquejada) ni la fila «AMB QUI» ni la forma del mig
   mostren el seu nom, inicials ni color.
4. **Diàleg a ≥ 600 dp** (`DialogSceneStrategy`, 560 dp): la nota ràpida i els fulls es veuen sencers i la fila de baix
   queda dins del diàleg.
5. **Text compartit des d'una altra app:** el «Qui» per defecte (`importedKind`) continua funcionant amb el selector nou, i
   tocar la forma del mig sense persona obre el selector i, en triar-ne una, la marca (`pickedFromChip`).

Com que no hi ha tests de UI instrumentats, cada punt es prova a l'emulador (`converses_37_2`) a la tasca que el toca, i
les previews noves en cobreixen els estats estàtics.

---

### Task 1: Peces del formulari a `:designsystem`

**Files:**
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/ShapeButton.kt`
- Create: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/EntryFormParts.kt`
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/ExpressivePreviews.kt`

**Interfaces:**
- Produces:
  - `ShapeButton(onClick, shape: RoundedPolygon, size: Dp, containerColor: Color, contentColor: Color, contentDescription: String?, modifier, enabled = true, selected: Boolean? = null, content: @Composable () -> Unit)`:
    sobrecàrrega amb ranura de contingut; la d'`icon` d'avui hi delega (el comportament no canvia).
  - `@Composable internal fun rememberMorphPulse(shape: RoundedPolygon, target: RoundedPolygon, trigger: Any?, pressed: Boolean): Shape`
    a `ShapeButton.kt`: pols d'anada i tornada cap a `target` quan canvia `trigger` (no a la primera composició), morph
    cap al cercle mentre `pressed`; sense moviment amb `rememberReduceMotion()`.
  - `fun WhoOption(selected: Boolean, onClick: () -> Unit, shape: RoundedPolygon, containerColor: Color, contentColor: Color, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, pulseTarget: RoundedPolygon = ExpressiveShapes.Circle, content: @Composable () -> Unit)`
    — decisions 4 i 5. Tota la columna (forma, etiqueta, barreta) és un sol `selectable(role = Role.RadioButton)` amb un
    `MutableInteractionSource` compartit (ripple a la forma); la forma és un `Surface` d'M3 de mida
    `min(92.dp, maxWidth)` dins d'un `BoxWithConstraints`. La descripció accessible és `label`.
  - `fun ExpressiveFilterChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier)` —
    `FilterChip` d'M3 amb la decisió 9.
  - `fun InfoPill(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier)`
    — `Surface(onClick)` d'M3 amb la decisió 10; `semantics(mergeDescendants = true)` amb `contentDescription`.
  - `fun SaveCookie(onClick: () -> Unit, label: String, contentDescription: String, enabled: Boolean, modifier: Modifier = Modifier)`
    — `ShapeButton` de 96 dp amb `Cookie9Sided` i la decisió 6 (colors `scheme.onPrimaryFixedVariant` / `scheme.primaryFixed`).

- [ ] **Step 1:** Abans de començar, comprova que `ShapeButton` (que embolica `FilledIconButton`) pot portar contingut
  arbitrari; si `WhoOption` no es pot fer sense escriure un component de zero més enllà del que diu aquí, **atura't i
  avisa** (regla de Bernat).
- [ ] **Step 2:** Implementa la sobrecàrrega, `rememberMorphPulse` i les quatre peces amb les signatures de dalt.
- [ ] **Step 3:** Afegeix previews a `ExpressivePreviews.kt`: `WhoOptionsPreview` (les tres opcions, Jo triada, clar i
  fosc), `ExpressiveFilterChipPreview` (triat i no), `InfoPillPreview` i `SaveCookiePreview` (activat i desactivat).
- [ ] **Step 4:** `./gradlew :designsystem:compileDebugKotlin ktlintCheck testDebugUnitTest` → BUILD SUCCESSFUL.
- [ ] **Step 5:** Commit: `Add the Expressive entry form parts: who option, filter chip, info pill and save cookie`.

### Task 2: `EntryForm` nou i `EntrySaveRow`

**Files:**
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/entry/EntryForm.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/entry/WhenSelector.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/entry/PasteButton.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/entry/EntryPreviews.kt`

**Interfaces:**
- Consumes: Task 1 (`WhoOption`, `ExpressiveFilterChip`, `InfoPill`, `SaveCookie`).
- Produces:
  - `EntryForm(state, person, channel, onChannelChange, modifier, customChannels, onOpenPro, focusText, onPickPerson, header, textFooter)`:
    igual que avui però **sense** `saveButton` ni la secció «Quan»; ordre: `header`, Qui, text, On (xips + `CustomChannelCard`).
  - `WhoSelector(state, person, modifier, onPickPerson)`: `Row(Modifier.selectableGroup().semantics { contentDescription = entry_who_title })`
    amb tres `WhoOption` de `weight(1f)` (decisions 2, 4 i 5; Jo amb `pulseTarget = ExpressiveShapes.Cookie9Sided`).
    La lògica d'`onSelect` d'avui (HEARD sense persona → `onPickPerson`, `kindTouched`) no canvia; la forma del mig només
    està desactivada si no hi ha persona ni `onPickPerson`.
  - `EntryTextField`: decisió de colors de Global Constraints via paràmetres nous de `FormTextField`
    (`containerColor`, `shape`, `textStyle`, `minHeight`), amb els valors d'avui per defecte perquè la tasca no canviï.
  - `ChannelChips`: `ExpressiveFilterChip` en lloc de `SelectableChip` (l'hàptic es queda). `SelectableChip` no canvia.
  - `@Composable fun WhenPill(choice: WhenChoice, onChoice: (WhenChoice) -> Unit, modifier: Modifier = Modifier)` a
    `WhenSelector.kt`: substitueix `WhenRow` (ja no té cap altre ús); fa servir `InfoPill` i els mateixos fulls.
  - `@Composable fun EntrySaveRow(state: EntryFormState, canSave: Boolean, saveDescription: String, onSave: () -> Unit, modifier: Modifier = Modifier)`
    a `EntryForm.kt`: `Row` amb `WhenPill(Modifier.weight(1f))` i `SaveCookie`, 12 dp entre peces, alineades al centre.
  - `PasteButton`: decisió 11.

- [ ] **Step 1:** Implementa els canvis de dalt. Compila: `./gradlew :app:compileDebugKotlin` (fallarà a
  `QuickNote.kt` i `NewEntrySheet.kt` si feien servir `saveButton`/`WhenRow`: no n'hi ha cap ús, però si en surt algun,
  arregla'l mantenint la pantalla com està fins a les tasques 3 i 4).
- [ ] **Step 2:** Actualitza les previews d'`EntryPreviews.kt` perquè mostrin `EntrySaveRow` sota el formulari.
- [ ] **Step 3:** `./gradlew ktlintCheck testDebugUnitTest` → BUILD SUCCESSFUL.
- [ ] **Step 4:** Commit: `Redesign EntryForm for 14d: shaped who selector, large text field, 44 dp chips and a save row`.

### Task 3: Nota ràpida (14d)

**Files:**
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/entry/QuickNote.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/entry/EntryPreviews.kt` (si cal per al tema)

**Interfaces:**
- Consumes: Task 2 (`EntryForm`, `EntrySaveRow`).
- Produces: `@Composable internal fun WithWhomRow(selected: PersonEntity?, noPeople: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier)`
  a `QuickNote.kt` (decisió 8). `PersonPicker` no canvia.

- [ ] **Step 1:** A `QuickNoteContent`: `PersonExpressiveTheme(selected?.color)` en lloc de `PersonTheme`; fons segons
  Global Constraints; `topBar` de la decisió 7 (sense «Desa»); el cos és una `Column(fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding())`
  amb una `Column(weight(1f).verticalScroll(...))` que porta `EntryForm` (amb `header = WithWhomRow`) i, fora del scroll,
  `EntrySaveRow(canSave = form.canSave && selected != null, saveDescription = save)` amb 16 dp als costats i 12 dp a baix.
  La resta (selector de persones, `pickedFromChip`, `importedKind`) no canvia.
- [ ] **Step 2:** `./gradlew ktlintCheck testDebugUnitTest :app:assembleDebug` → BUILD SUCCESSFUL.
- [ ] **Step 3:** Prova a l'emulador `converses_37_2` (mai el 5554): sense persona (forma del mig → selector), amb
  persona, amb persona protegida (desbloqueig, PIN 1234; Review Focus 3), teclat obert (Review Focus 1), text al 200 %
  (Review Focus 2), fosc i color dinàmic, compartir text des d'una altra app (Review Focus 5), «Elimina animacions» i
  pantalla gran (Review Focus 4). Desa una nota i comprova que surt al detall.
- [ ] **Step 4:** Commit: `Rebuild the quick note as 14d with a fixed when and save row`.

### Task 4: «Nova entrada» i «Edita entrada»

**Files:**
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/entry/NewEntrySheet.kt`

**Interfaces:**
- Consumes: Task 2 (`EntryForm`, `EntrySaveRow`).

- [ ] **Step 1:** A `NewEntrySheet`, `containerColor = rememberPersonPalette(person.color).detailBackground` (el full ja
  és dins del `PersonExpressiveTheme` del detall o de l'entrada; comprova-ho i, si no hi arriba, embolica'l). A
  `NewEntrySheetContent`, substitueix el `ConversesSaveButton` ample per `EntrySaveRow(canSave = form.canSave, saveDescription = if (isNew) save_to_timeline else save_changes)`,
  fora del scroll com ara. La capçalera del full no canvia.
- [ ] **Step 2:** `./gradlew ktlintCheck testDebugUnitTest :app:assembleDebug` → BUILD SUCCESSFUL.
- [ ] **Step 3:** Emulador: «Nova entrada» des del detall i «Edita» des de l'entrada (14c), amb teclat obert, 200 %, fosc
  i pantalla gran; desar canvia l'entrada i 14c mostra els valors nous.
- [ ] **Step 4:** Commit: `Use the 14d form and save row in the new and edit entry sheets`.

Les captures de referència no es regeneren en local: es fa amb l'etiqueta `update-screenshots` al PR (com a les fases
anteriors).
