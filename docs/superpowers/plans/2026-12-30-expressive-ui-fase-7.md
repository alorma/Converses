# UI Expressive · Fase 7 (moviment i accessibilitat) Implementation Plan

**Goal:** Tancar el moviment que falta de la proposta, corregir els talls amb el text al 200 % i mesurar el llistat amb
200 persones.

**Spec:** `docs/superpowers/specs/2026-11-27-expressive-ui-design.md` (fase 7); valors a
`docs/superpowers/specs/expressive-ui/INSTRUCCIONS.md` §7, §8 i §9.
Fase anterior: `docs/superpowers/plans/2026-11-28-expressive-ui-fase-6.md`.

## Restriccions

- Branca `expressive-ui`. Cap ViewModel, dada ni text nou. Els `@OptIn` expressius, només a `:designsystem`.
- A mida de lletra normal res no canvia de lloc, tret de la insígnia de recompte amb tres xifres i
  del sobretítol de la targeta destacada amb un nom llarg (dues línies).
- No es regeneren les captures de referència en local: ho fa l'etiqueta `update-screenshots` al PR.

## Què s'ha trobat (emulador, 200 persones, català, lletra al 200 %)

| On | Defecte |
| --- | --- |
| Llistat, fila | La pastilla de tasques té l'alçada fixa (20 dp) i talla la icona i el nombre |
| Llistat, fila | Els noms llargs es tallen a la primera línia |
| Capçalera de grup | El nombre surt de la insígnia de 34 dp amb dues xifres; el títol no pot passar a dues línies |
| Targeta destacada | El sobretítol, en una sola línia, perd el canal i el temps |
| Detall, entrada i nota ràpida | Sense talls |

## Tasques

- [x] **1. Text al 200 %:** alçada mínima (no fixa) a la pastilla de tasques; nom de la fila en dues línies quan la fila
  s'apila; insígnia que creix; títol de grup fins a dues línies i sobretítol de la targeta fins a tres.
- [x] **2. Moviment:** la targeta destacada entra amb una molla de 0,96 a 1, un sol cop; files i capçaleres amb
  `animateItem()` i els specs del `MotionScheme`.
- [x] **3. «Elimina animacions»:** comprovar-ho a l'emulador amb `animator_duration_scale` a 0. No cal observar el canvi
  en calent: Compose ja escala totes les animacions, i `rememberReduceMotion()` només evita el primer fotograma.
- [x] **4. Rendiment:** `gfxinfo` fent scroll amb 200 persones, en un build no depurable.
- [x] **5. Validació:** ktlint, tests, APK i emulador (clar, fosc, 100 %, 200 %).

## Resultats

- **Rendiment** (emulador, API 37, compilat amb `speed`, sense minificar; tres passades): entre el 0,45 % i el 0,72 % de
  fotogrames lents, percentil 99 de 18-19 ms i cap fil d'UI lent. En un mòbil real no s'ha mesurat.
- **Tauleta apaïsada** (simulada a 1280 dp): les dues columnes del detall, pendents de la fase 4, funcionen al 100 % i al
  200 %. Al 200 %, els textos del rail («Persones», «Arxivades») es parteixen; queda fora d'aquesta prova.
- **Sense provar:** TalkBack amb veu, plegable obert i sense Pro. Falta regenerar les captures (etiqueta del PR) i el
  Baseline Profile abans de publicar.
