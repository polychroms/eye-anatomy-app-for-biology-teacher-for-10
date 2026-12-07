# 👁️ Ochiul Magic — Anatomia Ochiului (Biologie, Clasa a VII-a)

Aplicație Android interactivă în limba română pentru elevii de **clasa a VII-a**, dedicată anatomiei și fiziologiei ochiului (analizatorul vizual) conform programei școlare de biologie din România.

## Funcționalități

- **🔍 Slider live de zoom pentru interfață (65%–115%)**: redimensionează instantaneu întreaga interfață în bara de sus (atinge procentul pentru reset la 100%).
- **👁️ Explorator anatomic interactiv**:
  - Secțiune sagitală detaliată prin globul ocular cu **14 structuri interactive**, zoom cu 2 degete (pinch-to-zoom) și filtre pe straturi (*Cele 3 tunici*, *Medii transparente*, *Organe anexe*).
  - Analogii intuitive cu **aparatul foto** pentru fiecare structură + simulare animată **Drumul luminii** și impulsul nervos spre creier.
  - Mini-întrebare de verificare rapidă pentru fiecare structură.
- **🧪 Laborator (4 simulatoare interactive)**:
  1. **Reflexul pupilar & Irisul**: controlează lumina, schimbă culoarea irisului și declanșează **testul cu bliț** (reflexul fotomotor).
  2. **Acomodarea & Defectele de vedere**: miopie, hipermetropie, bombarea cristalinului, ochelari cu lentile divergente / convergente și previzualizare live **„Cum vede elevul”**.
  3. **Experimentul Petei Oarbe**: test practic pe ecran (dispariția soarelui + **iluzia liniei unite** de către creier).
  4. **Conuri, Bastonașe & Daltonism**: vedere diurnă, nocturnă și 3 planșe Ishihara („74”, „42” și planșa de control „12”).
- **🎮 5 Moduri de Joc & Quiz**:
  1. **Atinge Structura pe Ochi** — identifică structurile direct pe diagrama fără etichete.
  2. **Detectivul Oftalmolog** — 6 cazuri clinice de pacienți cărora le pui diagnosticul corect.
  3. **Quiz Fulger (60s)** — întrebări contra-cronometru cu combo.
  4. **Ordonează Drumul!** — 4 puzzle-uri logice interactive.
  5. **Testul Final (10 întrebări)** — test complet cu explicații și confetti la scoruri mari.
- **📘 Cartonașe Rapide, Fișă, Insigne & Actualizări**: 8 cartonașe interactive (atinge ca să întorci), sinteză completă, 7 insigne de sesiune (fără stocare persistentă pe disc) și verificare automată / manuală de actualizări din GitHub Releases.

## Descărcare APK

Descarcă ultima versiune gata de instalare din secțiunea [**Releases**](https://github.com/polychroms/eye-anatomy-app-for-biology-teacher-for-10/releases).

## Compilare locală

```bash
./gradlew testDebugUnitTest assembleDebug
```
