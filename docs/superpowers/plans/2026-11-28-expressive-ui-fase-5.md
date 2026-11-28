# UI Expressive · Fase 5 (entrada, 14c) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tocar una bombolla del detall obre una pantalla pròpia de l'entrada (14c, `EntryRoute`) que substitueix el
full d'accions: text en gran, rajoles QUAN i ON i una graella amb les accions d'avui.

**Architecture:** Ruta nova `EntryRoute(personId, entryId)` apilada sobre `PersonRoute`. La pantalla fa servir una
instància pròpia de `PersonDetailViewModel` (la classe no canvia: ja té `updateEntry`, `moveEntry`, `deleteEntry`,
`countDay`, `deleteDay`, `otherPeople` i `customChannelNames`). El «Desfés» d'esborrar es mostra al detall en tornar-hi,
a través d'un pont de Koin com `PersonSelectionBridge`. Les peces visuals noves van a `designsystem.expressive`.

**Tech Stack:** Kotlin, Compose, Material 3 1.6.0-alpha01, Navigation 3, Koin, JUnit JVM, screenshot tests.

**Spec:** `docs/superpowers/specs/2026-11-27-expressive-ui-design.md` (fase 5); valors a
`docs/superpowers/specs/expressive-ui/INSTRUCCIONS.md` §6 «14c · Entrada» i `pantalles.html` (tauler 14c).
Fase anterior: `docs/superpowers/plans/2026-11-28-expressive-ui-fase-4.md`.

## Global Constraints

- Branca `expressive-ui`, sense feature flag. Components M3 sempre que existeixin; si cal fer-ne un de zero, **avisar
  Bernat abans**. Tots els `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` i `MaterialShapes` només a `:designsystem`.
- Textos a `strings.xml` en `values/` (en), `values-ca/` i `values-es/`.
- `app/schemas`, `PersonDetailViewModel.kt` i `ConversesRepository` no canvien. Cap escriptura nova.
- Persones protegides: a `EntryRoute` només s'hi arriba des del detall, que ja està desbloquejat. La pantalla adquireix
  `SecureWindow` si la persona és protegida (com `PersonDetailRoute`). Cap dada de l'entrada a l'analítica.
- Colors i tema: `PersonExpressiveTheme(person.color)` i fons `rememberPersonPalette(person.color).detailBackground`, igual
  que el detall.
- Mides (proposta): avatar de 40 dp; text 32 sp `weight(600)` (`ExpressiveType.quote`, o el rol de cita que hi hagi) en
  `palette.accent`; rajoles amb `palette.surface`, radi 32, QUAN 3/5 i ON 2/5, overline + fila de 48 dp amb el valor en
  display de 44 sp + línia de sota; graella de 236 dp amb columnes 2fr 1fr 1fr, dues files i 10 dp entre peces; «Edita»
  radi 44 en tinta ocupant les dues files; els quatre botons rodons (`CircleShape`, omplen la cel·la) en `palette.surface`.

## Decisions preses

Bernat (2026-11-28):
1. La graella només porta **les accions d'avui**, on les posa el disseny: «Edita» (el rectangle gran) i quatre rodons:
   Copia (`content_copy`), Mou a una altra persona (`swap_horiz`), Esborra el dia (`delete_sweep`) i Esborra (`delete`).
   Ni «Canvia el canal» ni «Fes-ne una tasca».

Proposades en aquest pla (la proposta no en diu res):
2. **Ruta i pantalla gran:** `EntryRoute` és `ListDetailSceneStrategy.detailPane()`: a ≥ 600 dp substitueix el detall al
   panell dret, i sempre porta la fletxa enrere (també al panell, perquè és l'única manera visible de tornar).
3. **Capçalera:** `TopAppBar` d'M3 transparent amb la fletxa i, com a títol, l'enllaç «NOM ›» (overline en
   `palette.accent` amb `chevron_right`). Tots dos tornen al detall (`pop`). A sota, la fila de qui: `HEARD` → `Avatar` de
   la persona (forma i color) i «Ho va dir en {nom}»; `SAID` → cercle de tinta amb `person` i «Ho vas dir tu»; `HAPPENED` →
   `Cookie9Sided` neutre amb `edit_note` i «Apunt» (les mateixes formes que el selector Qui de 14d).
4. **QUAN:** valor `DateUtils.getRelativeTimeSpanString` (el mateix que fa servir el llistat, «fa 2 h»); a sota,
   `dayLabel(data)` + «, a les » + `formatTime` («Avui, a les 19:12»). **ON:** el nom del grup del canal
   (`channelName(entry.channelType)`); a sota, el nom del canal propi si n'hi ha (`customChannelNames`); si no, la línia no
   surt. Valors de 44 sp amb `autoSize` (fins a 24 sp) i `maxLines = 1`, perquè «Presencial» o «fa 3 setmanes» no es tallin.
5. **Esborra el dia:** si el dia només té aquesta entrada (`countDay <= 1`), el botó surt desactivat (no s'amaga: la
   graella no queda coixa). La descripció accessible és la mateixa, i TalkBack en diu l'estat.
6. **Accions:**
   - Edita: `NewEntrySheet` en mode edició damunt de 14c (com avui); en desar, la pantalla es queda i mostra els valors nous.
   - Copia: com avui (hàptic, `Actions.EntryCopied`, porta-retalls); la pantalla es queda.
   - Mou: `MoveEntryDialog` amb `otherPeople`; en triar, `moveEntry` i `pop` al detall.
   - Esborra: `deleteEntry`, `EntryUndoBridge.post(entry)` i `pop`; el detall, en rebre-ho, mostra el «Desfés» d'avui
     (`restoreEntry`). Sense diàleg de confirmació, com avui.
   - Esborra el dia: `ConfirmDeleteDialog` d'avui; en confirmar, `deleteDay` i `pop`.
7. **L'entrada desapareix** (esborrada des d'un altre dispositiu) o la persona ja no hi és: `pop` (o `forgetPerson`), com fa
   el detall amb `onPersonGone`.
8. **Analítica:** res de nou. `EntryRoute.toScreen()` és `null` (no hi ha cap `Screen` nova al catàleg) i en obrir-la es
   continua enviant `Actions.EntryMenuOpened()`. Release notes: no (branca de prova).
9. `EntryActionsSheet` i `EntryActionsContent` desapareixen (i els seus previews/captures); `MoveEntryDialog` i
   `ConfirmDeleteDialog` es queden a `EntryActions.kt`.

## Review Focus

1. **Persona protegida:** 14c d'una protegida té `FLAG_SECURE` i només s'hi arriba després de desbloquejar; si es
   restaura després de mort de procés, no ensenya res que el detall no ensenyés. → comprovació a l'emulador (tasca 4).
2. **Esborra i Desfés:** esborrar torna al detall i la snackbar «Desfés» hi surt (també a pantalla gran, on 14c i el
   detall comparteixen panell); Desfés recupera l'entrada. → test del pont (tasca 1) i emulador (tasca 4).
3. **Pila de navegació:** amb dos panells, tocar una altra persona del llistat amb 14c obert substitueix 14c i el detall
   (no s'apila); esborrar la persona treu també les seves `EntryRoute`. → tests de `TopLevelBackStack` (tasca 1).
4. **Text al 200 % i textos llargs:** una entrada de 10 línies fa scroll; la graella creix en alçada sense trepitjar-se;
   QUAN i ON no es tallen a mitja paraula. → captura `entryScreenHugeFont` (tasca 3).
5. **TalkBack:** els quatre rodons porten contentDescription; «Esborra el dia» desactivat es llegeix desactivat; l'enllaç
   «NOM ›» és un botó que diu «Torna a {nom}». → semàntica (tasques 2 i 3) i emulador (tasca 4).

---

### Task 1: Ruta, pila i pont del Desfés

**Files:**
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/navigation/Routes.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/navigation/TopLevelBackStack.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/tracking/Screens.kt`
- Create: `app/src/main/java/com/alorma/contactnotes/ui/person/EntryUndoBridge.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/di/AppModules.kt`
- Test: el test existent de `TopLevelBackStack` (o `TopLevelBackStackTest.kt` si no n'hi ha) i `EntryUndoBridgeTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class EntryRoute(val personId: Long, val entryId: Long) : AppRoute`
  - `TopLevelBackStack`: `openPerson` treu també les `EntryRoute` del cim abans d'afegir la persona nova;
    `forgetPerson(id)` treu les `EntryRoute` amb aquest `personId`. `openPersonId` no canvia.
  - `EntryRoute.toScreen()` → `null`.
  - `class EntryUndoBridge { fun post(entry: EntryEntity); val deleted: Flow<EntryEntity> }` amb un
    `Channel(Channel.BUFFERED)` + `receiveAsFlow()` (l'esdeveniment espera que el detall torni a escoltar). `single` a Koin.

- [ ] **Step 1: Tests** de pila: amb `[People, Person(1), Entry(1, 5)]`, `openPerson(Person(2))` deixa `[People, Person(2)]`;
  `forgetPerson(1)` deixa `[People]`. Test del pont: un `post` abans de recollir arriba en recollir, i un sol cop.
- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests '*TopLevelBackStack*' --tests '*EntryUndoBridgeTest'` → FAIL.
- [ ] **Step 3:** Implementar les peces de l'Interfaces.
- [ ] **Step 4:** el mateix → PASS; `./gradlew ktlintCheck`.
- [ ] **Step 5:** Commit «Add the entry route and the undo bridge».

### Task 2: Rajola d'informació i graella d'accions

**Files:**
- Create: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/EntryParts.kt`
- Modify: `designsystem/src/main/java/com/alorma/contactnotes/designsystem/expressive/ExpressivePreviews.kt`

**Interfaces:**
- Produces:
  - `@Composable fun EntryInfoTile(overline: String, value: String, supporting: String?, palette: PersonPalette, modifier: Modifier = Modifier)`:
    `Surface` amb `palette.surface` i radi 32; overline (`ExpressiveType.overline`, `palette.accent`), una fila de 48 dp
    d'alçada mínima amb `value` en `ExpressiveType.display(44.sp)` (`autoSize` 24–44 sp, `maxLines = 1`) i `supporting`
    en `bodyMedium` si no és nul. Marge intern 18 dp.
  - `data class EntryGridAction(val icon: ImageVector, val description: String, val enabled: Boolean = true, val onClick: () -> Unit)`
  - `@Composable fun EntryActionGrid(primaryIcon: ImageVector, primaryLabel: String, onPrimary: () -> Unit, actions: List<EntryGridAction>, palette: PersonPalette, modifier: Modifier = Modifier)`:
    `Row` amb «Edita» (`Button` d'M3, `weight(2f)`, radi 44, `colorScheme.primary`/`onPrimary`, icona damunt del text) i
    dues columnes de pes 1 amb dues `FilledIconButton` d'M3 cadascuna (`CircleShape`, omplen la cel·la, contenidor
    `palette.surface`, icona en `palette.accent`). Exactament 4 `actions` (`require`). 10 dp de separació;
    `heightIn(min = 236.dp)` perquè creixi amb la lletra gran.

- [ ] **Step 1:** Implementar les dues peces.
- [ ] **Step 2:** Previews `EntryInfoTilesPreview` (QUAN i ON, amb i sense línia de sota, «fa 3 setmanes») i
  `EntryActionGridPreview` (una acció desactivada), clar i fosc, Mint i neutre.
- [ ] **Step 3:** `./gradlew :designsystem:compileDebugKotlin ktlintCheck` → BUILD SUCCESSFUL.
- [ ] **Step 4:** Commit «Add the expressive entry tiles and action grid».

### Task 3: Pantalla de l'entrada

**Files:**
- Create: `app/src/main/java/com/alorma/contactnotes/ui/person/EntryScreen.kt`
- Create: `app/src/main/java/com/alorma/contactnotes/ui/person/EntryScreenPreviews.kt`
- Modify: `app/src/main/res/values{,-ca,-es}/strings.xml`
- Modify: `app/src/screenshotTest/kotlin/com/alorma/contactnotes/ScreensScreenshotTests.kt`

**Interfaces:**
- Consumes: tasques 1 i 2; `PersonExpressiveTheme`, `rememberPersonPalette`, `Avatar`, `ShapeButton`/`ExpressiveShapes`,
  `NewEntrySheet`, `MoveEntryDialog`, `ConfirmDeleteDialog`, `whoLabel`, `dayLabel`, `formatTime`, `channelName`.
- Produces:
  - `@Composable fun EntryRoute(personId: Long, entryId: Long, onBack: () -> Unit, onOpenPro: (ProBenefit) -> Unit, onPersonGone: () -> Unit, viewModel: PersonDetailViewModel = koinViewModel(key = "entry-$personId", parameters = { parametersOf(personId) }))`
  - `@Composable fun EntryScreen(person: PersonEntity, entry: EntryEntity, customChannelName: String?, dayCount: Int, now: Instant, onBack: () -> Unit, onEdit: () -> Unit, onCopy: () -> Unit, onMove: () -> Unit, onDeleteDay: () -> Unit, onDelete: () -> Unit)` (sense estat, per a previews i captures).

- [ ] **Step 1:** `EntryRoute`: `SecureWindow` com a `PersonDetailRoute`; entrada = `state.entries.firstOrNull { it.id == entryId }`;
  si `!isLoading` i no hi ha persona → `onPersonGone`; si no hi ha entrada → `onBack`. `dayCount` amb `countDay`.
  Estats locals (desables) per a Edita, Mou i Esborra el dia; accions segons la decisió 6. `trackAction(Actions.EntryMenuOpened())`
  un sol cop en obrir-la.
- [ ] **Step 2:** `EntryScreen`: `Scaffold(containerColor = palette.detailBackground)`, `TopAppBar` de la decisió 3,
  contingut en `Column` desplaçable (`verticalScroll`, `padding` del Scaffold, 16 dp laterals): fila de qui, text, fila
  amb les dues `EntryInfoTile` (`weight(3f)` i `weight(2f)`, `IntrinsicSize.Min` perquè tinguin la mateixa alçada),
  `EntryActionGrid`. 24 dp entre blocs.
- [ ] **Step 3:** Strings en/ca/es: `entry_who_heard` («%1$s said it» / «Ho va dir en %1$s» / «Lo dijo %1$s»),
  `entry_who_said` («You said it» / «Ho vas dir tu» / «Lo dijiste tú»), `entry_who_note` (reaprofitar l'«Apunt» de
  `whoLabel` si ja existeix), `entry_when` («When» / «Quan» / «Cuándo»), `entry_where` («Where» / «On» / «Dónde»),
  `entry_day_at` («%1$s, at %2$s» / «%1$s, a les %2$s» / «%1$s, a las %2$s»), `entry_back_to_person` («Back to %1$s» /
  «Torna a %1$s» / «Volver a %1$s»). Abans de crear-ne cap, buscar si ja n'hi ha una d'equivalent. En català, «en {nom}»
  segueix l'article que ja fa servir l'app; si no n'hi ha cap criteri, preguntar.
- [ ] **Step 4:** Previews (`@PreviewLightDark`): `HEARD` amb canal propi, `SAID` sense, `HAPPENED`, nom llarg i lletra
  al 200 %. Captures `entryScreen`, `entryScreenNoteDark` i `entryScreenHugeFont`; treure les del full d'accions.
  No regenerar les referències en local (etiqueta `update-screenshots` al PR).
- [ ] **Step 5:** `./gradlew ktlintCheck :app:compileDebugKotlin` → BUILD SUCCESSFUL.
- [ ] **Step 6:** Commit «Add the expressive entry screen».

### Task 4: Connectar-ho i treure el full d'accions

**Files:**
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/AppNavigation.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/person/PersonDetailScreen.kt`
- Modify: `app/src/main/java/com/alorma/contactnotes/ui/person/EntryActions.kt`
- Delete/Modify: `app/src/main/java/com/alorma/contactnotes/ui/person/EntryActionsPreviews.kt`

- [ ] **Step 1:** `AppNavigation`: `entry<EntryRoute>(metadata = ListDetailSceneStrategy.detailPane())` dins de
  `DetailPanel(inPane = twoPane)`, amb `onBack = navigation::pop` i `onPersonGone = { navigation.forgetPerson(route.personId) }`.
  `PersonDetailRoute` rep `onOpenEntry: (EntryEntity) -> Unit = {}` → `navigation.navigate(EntryRoute(personId, it.id))`.
  La nota ràpida amb dos panells agafa també la persona d'una `EntryRoute` oberta (`openPersonId`).
- [ ] **Step 2:** `PersonDetailScreen`: tocar una bombolla crida `onOpenEntry`; treure `EntryAction.Menu`, `Edit`, `Move`,
  `ConfirmDeleteDay`, `actionEntryId` i `dayCount` si ja no es fan servir; recollir `EntryUndoBridge.deleted` en un
  `LaunchedEffect` i cridar el `showUndo` d'avui amb `viewModel.restoreEntry`.
- [ ] **Step 3:** Esborrar `EntryActionsSheet`, `EntryActionsContent`, `ActionRow` i els previews que en depenen.
- [ ] **Step 4:** `./gradlew ktlintCheck testDebugUnitTest :app:assembleDebug` → BUILD SUCCESSFUL.
- [ ] **Step 5:** Emulador `converses_37_2` (mai el 5554): instal·lar el debug, dades de mostra, i comprovar en clar i fosc
  els cinc punts de Review Focus: obrir una entrada de cada tipus, Edita, Copia, Mou, Esborra + Desfés, Esborra el dia (i
  desactivat amb una sola entrada), una persona protegida, lletra al 200 % i una pantalla gran (panell). Captures al
  ledger `.superpowers/sdd/2026-11-28-expressive-ui-fase-5/`.
- [ ] **Step 6:** Commit «Open the entry screen from the timeline and drop the actions sheet».
