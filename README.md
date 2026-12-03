# 👁️ Ochiul Magic — Anatomia Ochiului (Biologie, Clasa a VII-a)

Aplicație Android interactivă în limba română pentru elevii de **clasa a VII-a**, dedicată anatomiei și fiziologiei ochiului (analizatorul vizual) conform programei școlare de biologie din România.

## Funcționalități

- **🔍 Explorator anatomic interactiv**:
  - Secțiune sagitală detaliată prin globul ocular cu **14 structuri interactive** (*Sclerotică, Cornee, Coroidă, Corp ciliar, Iris, Pupilă, Umoare apoasă, Cristalin, Umoare vitroasă, Retină, Pată galbenă, Pată oarbă, Nerv optic, Organe anexe*).
  - Filtre pe straturi (*Cele 3 tunici*, *Medii transparente*, *Organe anexe*).
  - Simulare animată **Drumul luminii** cu formarea imaginii reale, mai mici și răsturnate pe retină + impulsul nervos spre creier.
  - Mini-întrebare de verificare rapidă pentru fiecare structură (+XP).
- **🧪 Laborator (4 simulatoare interactive)**:
  1. **Reflexul pupilar & Irisul**: controlează intensitatea luminii și observă contracția mușchilor circulari/radiari ai irisului (mioză / midriază) și schimbarea culorii irisului.
  2. **Acomodarea & Defectele de vedere**: miopie, hipermetropie, bombarea cristalinului și corectarea cu lentile divergente / convergente.
  3. **Experimentul Petei Oarbe**: test practic direct pe ecranul telefonului.
  4. **Conuri, Bastonașe & Daltonism**: vedere diurnă color, vedere nocturnă alb-negru și test Ishihara („74”) în simulare de daltonism roșu-verde.
- **🎮 4 Moduri de Joc & Quiz**:
  1. **Atinge Structura pe Ochi** — identifică structurile direct pe desenul fără etichete.
  2. **Quiz Fulger (60s)** — întrebări rapide cu sistem de combo.
  3. **Ordonează Drumul!** — puzzle-uri tactile cu drumul luminii, cele 3 tunici, impulsul nervos și corectarea miopiei.
  4. **Testul pentru Nota 10** — test complet de 10 întrebări cu notare românească de la **1 la 10** și diplomă.
- **📘 Fișă de Recapitulare & Insigne**: sinteză rapidă pentru test/teză, XP, notă estimată și 6 insigne de colecționat.

## Descărcare APK

Descarcă ultima versiune gata de instalare din secțiunea [**Releases**](https://github.com/polychroms/eye-anatomy-app-for-biology-teacher-for-10/releases).

## Compilare locală

```bash
./gradlew testDebugUnitTest assembleDebug
```

Pentru release semnat:
```bash
KEYSTORE_PATH=/cale/spre/keystore.jks KEYSTORE_PASSWORD=... KEY_ALIAS=... KEY_PASSWORD=... ./gradlew assembleRelease
```
