package ro.biologie.ochiul.data

enum class EyeCategory(val title: String) {
    TUNICA_EXTERNA("Tunica externă"),
    TUNICA_MEDIE("Tunica medie"),
    TUNICA_INTERNA("Tunica internă"),
    MEDII_TRANSPARENTE("Medii transparente"),
    ORGANE_ANEXE("Organe anexe")
}

enum class EyePartId {
    SCLEROTICA,
    CORNEEA,
    COROIDA,
    CORP_CILIAR,
    IRIS,
    PUPILA,
    CRISTALIN,
    UMOARE_APOASA,
    UMOARE_VITROASA,
    RETINA,
    PATA_GALBENA,
    PATA_OARBA,
    NERV_OPTIC,
    ANEXE
}

enum class EyeDefect(val label: String) {
    NORMAL("Ochi normal"),
    MIOPIE("Miopie"),
    HIPERMETROPIE("Hipermetropie")
}

data class EyePart(
    val id: EyePartId,
    val name: String,
    val layerTags: Set<EyeCategory>,
    val badgeLabel: String,
    val accentColor: Int,
    val cameraAnalogy: String,
    val summary: String,
    val funFact: String,
    val miniQuestion: String,
    val miniOptions: List<String>,
    val miniCorrectIndex: Int
)

data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val isMyth: Boolean = false
)

data class OrderPuzzle(
    val id: String,
    val title: String,
    val instruction: String,
    val correctOrder: List<String>,
    val explanation: String
)

data class ClinicalCase(
    val patientEmoji: String,
    val patientName: String,
    val symptoms: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val diagnosisNote: String
)

data class Flashcard(
    val term: String,
    val definition: String
)

data class BadgeDef(
    val id: String,
    val icon: String,
    val title: String,
    val requirement: String
)

object EyeData {

    val parts: List<EyePart> = listOf(
        EyePart(
            id = EyePartId.SCLEROTICA,
            name = "Sclerotica",
            layerTags = setOf(EyeCategory.TUNICA_EXTERNA),
            badgeLabel = "Tunica externă (fibroasă)",
            accentColor = 0xFFCBD5E1.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Carcasa solidă și rezistentă",
            summary = "Este „albul ochiului” — o membrană groasă, opacă și foarte rezistentă. Protejează interiorul globului ocular, îi păstrează forma rotundă și oferă loc de prindere pentru mușchii care mișcă ochiul.",
            funFact = "La oameni, sclerotica este albă și vizibilă, ceea ce ne ajută să vedem ușor încotro privește cineva.",
            miniQuestion = "Ce rol principal are sclerotica?",
            miniOptions = listOf("Formează imaginea", "Protejează și menține forma ochiului", "Reglează lumina"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.CORNEEA,
            name = "Corneea",
            layerTags = setOf(EyeCategory.TUNICA_EXTERNA, EyeCategory.MEDII_TRANSPARENTE),
            badgeLabel = "Tunica externă • Mediu transparent",
            accentColor = 0xFF38BDF8.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Sticla protectoare din fața obiectivului",
            summary = "Continuă sclerotica în partea din față a ochiului, fiind bombată și complet transparentă. Nu are vase de sânge (primește oxigen direct din aer și umoarea apoasă), dar are multe terminații nervoase și refractă puternic razele de lumină.",
            funFact = "Corneea este singurul țesut transparent de la suprafața corpului și se vindecă extrem de repede după zgârieturi mici!",
            miniQuestion = "De ce NU are corneea vase de sânge?",
            miniOptions = listOf("Ca să fie complet transparentă", "Pentru că nu e vie", "Pentru că e făcută din os"),
            miniCorrectIndex = 0
        ),
        EyePart(
            id = EyePartId.COROIDA,
            name = "Coroida",
            layerTags = setOf(EyeCategory.TUNICA_MEDIE),
            badgeLabel = "Tunica medie (vasculară)",
            accentColor = 0xFFE11D48.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Interiorul negru mat (camera obscură)",
            summary = "Este stratul mijlociu al globului ocular, foarte bogat în vase de sânge care hrănesc retina și celelalte structuri. Conține și pigment închis (melanină) care absoarbe lumina în exces, transformând ochiul într-o „cameră obscură”.",
            funFact = "Efectul de „ochi roșii” din pozele cu bliț apare când lumina se reflectă direct din vasele de sânge ale coroidei!",
            miniQuestion = "Ce conține coroida din abundență?",
            miniOptions = listOf("Celule cu conuri", "Vase de sânge și pigment închis", "Lichid gelatinos"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.CORP_CILIAR,
            name = "Corpul ciliar",
            layerTags = setOf(EyeCategory.TUNICA_MEDIE),
            badgeLabel = "Tunica medie (vasculară)",
            accentColor = 0xFFFB7185.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Motorul de autofocus al lentilei",
            summary = "Se află în continuarea coroidei și este alcătuit din mușchiul ciliar și procesele ciliare. Mușchiul ciliar trage sau relaxează ligamentele suspensoare pentru a modifica curbura cristalinului (acomodarea), iar procesele ciliare produc umoarea apoasă.",
            funFact = "Când stai mult cu ochii în telefon la 20 cm, mușchiul ciliar lucrează continuu — de aceea pauza la fiecare 20 de minute relaxează ochii!",
            miniQuestion = "Ce structură este modificată de mușchiul ciliar?",
            miniOptions = listOf("Sclerotica", "Cristalinul", "Nervul optic"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.IRIS,
            name = "Irisul",
            layerTags = setOf(EyeCategory.TUNICA_MEDIE),
            badgeLabel = "Tunica medie (vasculară)",
            accentColor = 0xFF0EA5E9.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Diafragma care reglează lumina",
            summary = "Este partea colorată a ochiului (căprui, verde, albastru), situată în fața cristalinului. Conține fibre musculare circulare și radiare care micșorează sau măresc pupila ca să controleze câtă lumină intră în ochi.",
            funFact = "Desenul irisului este unic pentru fiecare persoană — mai unic chiar decât amprenta degetului!",
            miniQuestion = "Ce determină culoarea irisului?",
            miniOptions = listOf("Cantitatea de pigment (melanină)", "Culoarea sângelui", "Forma pupilei"),
            miniCorrectIndex = 0
        ),
        EyePart(
            id = EyePartId.PUPILA,
            name = "Pupila",
            layerTags = setOf(EyeCategory.TUNICA_MEDIE),
            badgeLabel = "Orificiu în centrul irisului",
            accentColor = 0xFF94A3B8.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Deschiderea centrală a diafragmei",
            summary = "Nu este o structură solidă, ci orificiul negru din mijlocul irisului prin care intră lumina în interiorul ochiului. La lumină puternică se micșorează, iar la întuneric se dilată pentru a capta mai multă lumină.",
            funFact = "Pupila pare neagră pentru că aproape toată lumina care intră este absorbită în interiorul ochiului, nu iese înapoi.",
            miniQuestion = "Cum reacționează pupila când ieși afară în soare puternic?",
            miniOptions = listOf("Se mărește", "Se micșorează", "Dispare complet"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.UMOARE_APOASA,
            name = "Umoarea apoasă",
            layerTags = setOf(EyeCategory.MEDII_TRANSPARENTE),
            badgeLabel = "Mediu transparent",
            accentColor = 0xFF67E8F9.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Mediul optic limpede dintre lentile",
            summary = "Este un lichid limpede și transparent situat între cornee și cristalin. Hrănește corneea și cristalinul (care nu au vase de sânge) și menține forma bombată a părții din față a ochiului.",
            funFact = "Umoarea apoasă se reînnoiește complet de mai multe ori pe zi!",
            miniQuestion = "Unde se găsește umoarea apoasă?",
            miniOptions = listOf("Între cornee și cristalin", "În spatele retinei", "În nervul optic"),
            miniCorrectIndex = 0
        ),
        EyePart(
            id = EyePartId.CRISTALIN,
            name = "Cristalinul",
            layerTags = setOf(EyeCategory.MEDII_TRANSPARENTE),
            badgeLabel = "Mediu transparent • Lentilă",
            accentColor = 0xFF60A5FA.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Lentila internă care focalizează clar",
            summary = "Este o lentilă biconvexă, transparentă și elastică, așezată în spatele irisului. Își schimbă bombarea (se bombează pentru aproape, se aplatizează pentru departe) ca să focalizeze clar razele de lumină exact pe retină.",
            funFact = "Cristalinul este mai elastic în copilărie; la 13 ani poți focaliza clar chiar și la 8-10 cm de ochi!",
            miniQuestion = "Ce tip de lentilă este cristalinul?",
            miniOptions = listOf("Lentilă biconcavă (divergentă)", "Lentilă biconvexă (convergentă)", "Oglindă plană"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.UMOARE_VITROASA,
            name = "Umoarea vitroasă (Corpul vitros)",
            layerTags = setOf(EyeCategory.MEDII_TRANSPARENTE),
            badgeLabel = "Mediu transparent",
            accentColor = 0xFF38BDF8.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Camera internă transparentă până la senzor",
            summary = "Este o substanță gelatinoasă, transparentă (99% apă și fibre fine), care umple cea mai mare cavitate a ochiului, între cristalin și retină. Lasă lumina să treacă și presează ușor retina pe peretele ochiului.",
            funFact = "Spre deosebire de umoarea apoasă, corpul vitros nu se înlocuiește pe parcursul vieții.",
            miniQuestion = "Ce consistență are umoarea vitroasă?",
            miniOptions = listOf("Osoasă", "Gelatinoasă și transparentă", "Gazoasă"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.RETINA,
            name = "Retina",
            layerTags = setOf(EyeCategory.TUNICA_INTERNA),
            badgeLabel = "Tunica internă (nervoasă)",
            accentColor = 0xFFF59E0B.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Senzorul digital pe care se formează poza",
            summary = "Este stratul cel mai intern și sensibil la lumină. Conține milioane de celule fotoreceptoare: conuri (vedere diurnă și în culori) și bastonașe (vedere nocturnă, alb-negru). Pe retină se formează imaginea reală, mai mică și răsturnată.",
            funFact = "Deși pe retină lumea apare cu susul în jos, creierul întoarce automat imaginea așa încât o vedem normal!",
            miniQuestion = "Cum este imaginea formată pe retină?",
            miniOptions = listOf("Dreaptă și mărită", "Reală, mai mică și răsturnată", "Invizibilă"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.PATA_GALBENA,
            name = "Pata galbenă (Macula)",
            layerTags = setOf(EyeCategory.TUNICA_INTERNA),
            badgeLabel = "Tunica internă • Vedere clară",
            accentColor = 0xFFFACC15.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Zona centrală Ultra-HD a senzorului",
            summary = "Este zona specială a retinei aflată chiar pe axul optic, unde se concentrează celulele cu conuri (mai ales în centrul numit fovee). Aici vederea are cea mai mare claritate și percepem cele mai fine detalii și culori.",
            funFact = "Când citești acest text, ochii tăi mișcă fiecare cuvânt exact pe pata galbenă!",
            miniQuestion = "Ce celule predomină în pata galbenă?",
            miniOptions = listOf("Celule cu conuri", "Celule osoase", "Nu are celule receptoare"),
            miniCorrectIndex = 0
        ),
        EyePart(
            id = EyePartId.PATA_OARBA,
            name = "Pata oarbă",
            layerTags = setOf(EyeCategory.TUNICA_INTERNA),
            badgeLabel = "Tunica internă • Fără receptori",
            accentColor = 0xFFA855F7.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Orificiul pe unde ies cablurile din senzor",
            summary = "Este locul de pe retină pe unde fibrele nervoase se strâng și ies din globul ocular formând nervul optic. Nu conține nici conuri, nici bastonașe, deci aici nu se formează nicio imagine vizuală.",
            funFact = "Nu observi pata oarbă în viața de zi cu zi deoarece celălalt ochi acoperă zona, iar creierul „completează” lipsa!",
            miniQuestion = "De ce nu vedem un obiect când imaginea lui cade pe pata oarbă?",
            miniOptions = listOf("Este prea întuneric acolo", "Lipsesc celulele fotoreceptoare (conuri și bastonașe)", "Cristalinul o blochează"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.NERV_OPTIC,
            name = "Nervul optic",
            layerTags = setOf(EyeCategory.TUNICA_INTERNA),
            badgeLabel = "Cale nervoasă spre creier",
            accentColor = 0xFFC084FC.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Cablul de date către procesor (creier)",
            summary = "Este format din peste un milion de fibre nervoase care pornesc din retină prin pata oarbă. Transportă impulsurile nervoase (semnale electrice) până în aria vizuală din lobul occipital al creierului.",
            funFact = "Noi nu „vedem” doar cu ochii — ochii captează lumina, dar creierul este cel care construiește cu adevărat imaginea!",
            miniQuestion = "Unde trimite nervul optic semnalele?",
            miniOptions = listOf("La inimă", "La lobul occipital al creierului", "La mușchii pleoapei"),
            miniCorrectIndex = 1
        ),
        EyePart(
            id = EyePartId.ANEXE,
            name = "Organe anexe (Mușchi, Pleoape, Glande)",
            layerTags = setOf(EyeCategory.ORGANE_ANEXE),
            badgeLabel = "Organe anexe (protecție & mișcare)",
            accentColor = 0xFFF43F5E.toInt(),
            cameraAnalogy = "📷 Ca într-un aparat foto: Capacul de protecție, ștergătorul și trepiedul mobil",
            summary = "Includ organele de protecție (sprâncenele opresc transpirația, pleoapele și genele feresc de praf, glandele lacrimale curăță cu lacrimi antibacteriene, conjunctiva) și cei 6 mușchi extrinseci care rotesc globul ocular în toate direcțiile.",
            funFact = "Clipim de aproximativ 15–20 de ori pe minut fără să ne gândim, ca un ștergător natural pentru cornee!",
            miniQuestion = "Câți mușchi extrinseci mișcă fiecare glob ocular?",
            miniOptions = listOf("2 mușchi", "6 mușchi", "20 de mușchi"),
            miniCorrectIndex = 1
        )
    )

    fun partById(id: EyePartId): EyePart = parts.first { it.id == id }

    val quizQuestions: List<QuizQuestion> = listOf(
        QuizQuestion(
            prompt = "Care sunt cele 3 tunici ale globului ocular, de la exterior spre interior?",
            options = listOf(
                "Sclerotica, coroida, retina",
                "Corneea, cristalinul, pupila",
                "Retina, coroida, sclerotica",
                "Irisul, cristalinul, nervul optic"
            ),
            correctIndex = 0,
            explanation = "De la exterior spre interior: tunica externă (sclerotică + cornee), tunica medie (coroidă + corp ciliar + iris) și tunica internă (retina)."
        ),
        QuizQuestion(
            prompt = "Ce structură formează partea anterioară, transparentă a tunicii externe?",
            options = listOf("Sclerotica", "Corneea", "Retina", "Coroida"),
            correctIndex = 1,
            explanation = "Tunica externă are două părți: sclerotica (albă, opacă, în spate și lateral) și corneea (transparentă, în față)."
        ),
        QuizQuestion(
            prompt = "Care tunică a ochiului este bogată în vase de sânge și hrănește globul ocular?",
            options = listOf("Tunica externă", "Tunica medie (coroida)", "Tunica internă", "Cristalinul"),
            correctIndex = 1,
            explanation = "Tunica medie se numește și tunică vasculară; coroida conține vase de sânge pentru nutriție și pigment închis."
        ),
        QuizQuestion(
            prompt = "Din ce tunică fac parte irisul și corpul ciliar?",
            options = listOf("Tunica externă", "Tunica medie", "Tunica internă", "Organele anexe"),
            correctIndex = 1,
            explanation = "Tunica medie (vasculară) cuprinde coroida, corpul ciliar și irisul."
        ),
        QuizQuestion(
            prompt = "Unde sunt localizate celulele fotoreceptoare (cu conuri și bastonașe)?",
            options = listOf("În coroidă", "În cristalin", "În retină", "În cornee"),
            correctIndex = 2,
            explanation = "Retina este tunica internă (nervoasă) și conține celulele cu conuri și celulele cu bastonașe."
        ),
        QuizQuestion(
            prompt = "Care structură a ochiului NU conține celule fotoreceptoare și nu percepe lumina?",
            options = listOf("Pata galbenă", "Foveea", "Pata oarbă", "Retina periferică"),
            correctIndex = 2,
            explanation = "Pata oarbă este locul pe unde iese nervul optic; acolo nu există nici conuri, nici bastonașe."
        ),
        QuizQuestion(
            prompt = "Ce zonă a retinei asigură vederea cea mai clară a detaliilor și culorilor?",
            options = listOf("Pata oarbă", "Pata galbenă (macula)", "Coroida", "Sclerotica"),
            correctIndex = 1,
            explanation = "Pata galbenă are cea mai mare densitate de celule cu conuri, oferind claritate maximă."
        ),
        QuizQuestion(
            prompt = "Care este ordinea corectă a mediilor transparente străbătute de lumină?",
            options = listOf(
                "Cornee → Umoare apoasă → Cristalin → Umoare vitroasă",
                "Cristalin → Cornee → Umoare vitroasă → Umoare apoasă",
                "Pupilă → Sclerotică → Coroidă → Retină",
                "Umoare apoasă → Cornee → Retină → Cristalin"
            ),
            correctIndex = 0,
            explanation = "Lumina trece prin: cornee → umoare apoasă (în camera anterioară) → cristalin → umoare vitroasă → retină."
        ),
        QuizQuestion(
            prompt = "Ce rol are cristalinul în formarea imaginii?",
            options = listOf(
                "Produce lacrimi pentru spălarea ochiului",
                "Este o lentilă biconvexă care focalizează razele pe retină",
                "Transportă impulsuri nervoase la creier",
                "Absorbe lumina ca o cameră obscură"
            ),
            correctIndex = 1,
            explanation = "Cristalinul este o lentilă biconvexă elastică ce își modifică bombarea pentru a focaliza clar pe retină."
        ),
        QuizQuestion(
            prompt = "Ce structură musculară modifică bombarea cristalinului în timpul acomodării?",
            options = listOf("Mușchiul ciliar", "Sclerotica", "Pleoapa superioară", "Pata galbenă"),
            correctIndex = 0,
            explanation = "Mușchiul ciliar din corpul ciliar controlează curbura cristalinului prin ligamentele suspensoare."
        ),
        QuizQuestion(
            prompt = "Ce substanță umple cea mai mare cavitate a ochiului, în spatele cristalinului?",
            options = listOf("Umoarea apoasă", "Umoarea vitroasă (corpul vitros)", "Melanina", "Limfa"),
            correctIndex = 1,
            explanation = "Corpul vitros (umoarea vitroasă) este un gel transparent care umple camera posterioară și menține forma ochiului."
        ),
        QuizQuestion(
            prompt = "Ce se află între cornee și cristalin?",
            options = listOf("Umoarea vitroasă", "Umoarea apoasă și irisul", "Nervul optic", "Coroida"),
            correctIndex = 1,
            explanation = "Între cornee și cristalin se află camera anterioară plină cu umoare apoasă, iar irisul (cu pupila în centru) stă chiar în fața cristalinului."
        ),
        QuizQuestion(
            prompt = "Ce rol are irisul?",
            options = listOf(
                "Reglează diametrul pupilei și cantitatea de lumină",
                "Formează imaginea răsturnată",
                "Hrănește sclerotica",
                "Produce umoarea vitroasă"
            ),
            correctIndex = 0,
            explanation = "Irisul funcționează ca diafragma unui aparat foto, micșorând pupila la lumină și mărind-o la întuneric."
        ),
        QuizQuestion(
            prompt = "Ce tip de celule din retină asigură vederea în culori și la lumină puternică?",
            options = listOf("Celulele cu bastonașe", "Celulele cu conuri", "Celulele ciliate", "Neutronii"),
            correctIndex = 1,
            explanation = "Celulele cu conuri sunt responsabile pentru vederea diurnă și perceperea culorilor (roșu, verde, albastru)."
        ),
        QuizQuestion(
            prompt = "Când intri într-o cameră întunecată, ce celule te ajută să distingi contururile?",
            options = listOf("Celulele cu bastonașe", "Celulele cu conuri", "Celulele din cornee", "Ligamentele ciliare"),
            correctIndex = 0,
            explanation = "Celulele cu bastonașe sunt foarte sensibile la lumină slabă și asigură vederea nocturnă (alb-negru)."
        ),
        QuizQuestion(
            prompt = "Care dintre următoarele NU este un organ anex al ochiului?",
            options = listOf("Glanda lacrimală", "Pleoapele și genele", "Mușchii extrinseci", "Cristalinul"),
            correctIndex = 3,
            explanation = "Cristalinul face parte din globul ocular (medii transparente), nu din organele anexe."
        ),
        QuizQuestion(
            prompt = "Ce rol au glandele lacrimale?",
            options = listOf(
                "Produc lacrimi ce umezesc, curăță și dezinfectează ochiul",
                "Focalizează imaginea pe pata galbenă",
                "Colorează irisul",
                "Mișcă globul ocular"
            ),
            correctIndex = 0,
            explanation = "Lacrimile conțin lizozim, o substanță cu rol antibacterian, și mențin corneea umedă și curată."
        ),
        QuizQuestion(
            prompt = "Ce membrană subțire căptușește interiorul pleoapelor și partea din față a sclerei?",
            options = listOf("Retina", "Conjunctiva", "Coroida", "Umoarea apoasă"),
            correctIndex = 1,
            explanation = "Conjunctiva protejează partea anterioară a ochiului (inflamarea ei se numește conjunctivită)."
        ),
        QuizQuestion(
            prompt = "Cum este imaginea care se formează pe retină?",
            options = listOf(
                "Virtuală, dreaptă și mărită",
                "Reală, mai mică și răsturnată",
                "Reală, egală și dreaptă",
                "Răsturnată și mărită"
            ),
            correctIndex = 1,
            explanation = "Sistemul optic al ochiului proiectează pe retină o imagine reală, mai mică și răsturnată, pe care creierul o interpretează corect."
        ),
        QuizQuestion(
            prompt = "Andrei stă în ultima bancă și nu vede clar ce scrie profesoara pe tablă, dar citește ușor din caiet. Ce defect are?",
            options = listOf("Hipermetropie", "Miopie", "Daltonism", "Conjunctivită"),
            correctIndex = 1,
            explanation = "În miopie, razele se focalizează înaintea retinei; persoana vede bine aproape, dar neclar la distanță."
        ),
        QuizQuestion(
            prompt = "Cu ce tip de lentile se corectează miopia?",
            options = listOf("Lentile convergente (biconvexe)", "Lentile divergente (biconcave)", "Lentile opace", "Nu se poate corecta"),
            correctIndex = 1,
            explanation = "Lentilele divergente (biconcave) împrăștie ușor razele de lumină astfel încât focalizarea să ajungă exact pe retină."
        ),
        QuizQuestion(
            prompt = "Unde se formează imaginea într-un ochi cu hipermetropie (fără ochelari)?",
            options = listOf(
                "Înaintea retinei",
                "Chiar pe pata galbenă",
                "În spatele retinei",
                "Pe cornee"
            ),
            correctIndex = 2,
            explanation = "În hipermetropie, globul ocular este prea scurt sau cristalinul prea aplatizat, iar imaginea se formează în spatele retinei (se corectează cu lentile convergente)."
        ),
        QuizQuestion(
            prompt = "Ce defect apare din cauza funcționării anormale a unor celule cu conuri, ducând la confundarea roșului cu verdele?",
            options = listOf("Miopia", "Astigmatismul", "Daltonismul", "Hipermetropia"),
            correctIndex = 2,
            explanation = "Daltonismul este un defect genetic al celulelor cu conuri din retină, afectând perceperea anumitor culori."
        ),
        QuizQuestion(
            prompt = "MIT sau ADEVĂR: Corneea conține numeroase vase de sânge care îi dau culoarea albă.",
            options = listOf("ADEVĂRAT", "MIT (Fals)"),
            correctIndex = 1,
            explanation = "MIT! Sclerotica este albă; corneea este transparentă și NU are vase de sânge, tocmai ca lumina să treacă nestingherită.",
            isMyth = true
        ),
        QuizQuestion(
            prompt = "MIT sau ADEVĂR: Pupila este o lentilă mică și neagră aflată în spatele irisului.",
            options = listOf("ADEVĂRAT", "MIT (Fals)"),
            correctIndex = 1,
            explanation = "MIT! Pupila nu este o lentilă și nici un obiect solid — este doar orificiul din centrul irisului prin care pătrunde lumina.",
            isMyth = true
        ),
        QuizQuestion(
            prompt = "MIT sau ADEVĂR: Creierul (lobul occipital) este cel care „întoarce” imaginea răsturnată de pe retină.",
            options = listOf("ADEVĂRAT", "MIT (Fals)"),
            correctIndex = 0,
            explanation = "ADEVĂRAT! Ochiul formează imaginea răsturnată pe retină, iar creierul o redresează și o interpretează.",
            isMyth = true
        ),
        QuizQuestion(
            prompt = "MIT sau ADEVĂR: Pentru a proteja ochii la citit, cartea trebuie ținută la circa 25–30 cm, cu lumină bună.",
            options = listOf("ADEVĂRAT", "MIT (Fals)"),
            correctIndex = 0,
            explanation = "ADEVĂRAT! Distanța de 25–30 cm previne suprasolicitarea mușchiului ciliar și oboseala oculară.",
            isMyth = true
        )
    )

    val orderPuzzles: List<OrderPuzzle> = listOf(
        OrderPuzzle(
            id = "light_path",
            title = "1. Drumul luminii prin ochi",
            instruction = "Atinge structurile în ordinea exactă în care le străbate o rază de lumină până la retină:",
            correctOrder = listOf("Corneea", "Umoarea apoasă", "Pupila", "Cristalinul", "Umoarea vitroasă", "Retina"),
            explanation = "Lumina intră prin cornee, trece prin umoarea apoasă, pătrunde prin pupilă, este focalizată de cristalin, străbate umoarea vitroasă și ajunge pe retină."
        ),
        OrderPuzzle(
            id = "tunics_order",
            title = "2. Cele 3 tunici ale ochiului",
            instruction = "Ordonează învelișurile globului ocular de la EXTERIOR spre INTERIOR:",
            correctOrder = listOf("Sclerotica (externă)", "Coroida (medie)", "Retina (internă)"),
            explanation = "Globul ocular are 3 tunici concentrice: tunica externă fibroasă (sclerotica), tunica medie vasculară (coroida) și tunica internă nervoasă (retina)."
        ),
        OrderPuzzle(
            id = "nerve_signal",
            title = "3. De la lumină la imagine conștientă",
            instruction = "Ordonează etapele formării senzației vizuale:",
            correctOrder = listOf("Lumina excită conurile și bastonașele", "Se formează impulsul nervos", "Nervul optic transmite semnalul", "Lobul occipital interpretează imaginea"),
            explanation = "Fotoreceptorii din retină transformă lumina în impuls nervos, nervul optic îl duce la creier, iar lobul occipital creează imaginea dreaptă."
        ),
        OrderPuzzle(
            id = "myopia_fix",
            title = "4. Cum corectăm miopia?",
            instruction = "Pune în ordine logică pașii de la problemă la soluție:",
            correctOrder = listOf("Razele focalizează înaintea retinei", "Vedem neclar la distanță", "Folosim lentile divergente", "Imaginea se mută exact pe retină"),
            explanation = "În miopie imaginea cade înaintea retinei; lentila divergentă (biconcavă) îndepărtează puțin razele și le aduce exact pe retină."
        )
    )

    val clinicalCases: List<ClinicalCase> = listOf(
        ClinicalCase(
            patientEmoji = "🧑‍🎓",
            patientName = "Vlad, 13 ani",
            symptoms = "„Doamna doctor, când stau în ultima bancă văd scrisul de pe tablă în ceață, dar pe telefon și în caiet văd super clar!”",
            question = "Ce diagnostic pui și ce ochelari îi prescrii lui Vlad?",
            options = listOf(
                "Miopie → lentile divergente (biconcave)",
                "Hipermetropie → lentile convergente (biconvexe)",
                "Daltonism → lentile opace",
                "Cataractă → picături cu lizozim"
            ),
            correctIndex = 0,
            diagnosisNote = "Vlad are miopie: imaginea obiectelor îndepărtate se formează înaintea retinei, iar lentilele divergente o readuc exact pe retină."
        ),
        ClinicalCase(
            patientEmoji = "👧",
            patientName = "Daria, 13 ani",
            symptoms = "„Când citesc de aproape mă dor ochii și literele par neclare, dar văd perfect semnele de circulație de la capătul străzii!”",
            question = "Unde se formează focarul în ochiul Dariei și cum îl corectăm?",
            options = listOf(
                "În spatele retinei (Hipermetropie) → lentile convergente",
                "Înaintea retinei (Miopie) → lentile divergente",
                "Pe pata oarbă → nu are nevoie de lentile",
                "Pe cornee → lentile negre"
            ),
            correctIndex = 0,
            diagnosisNote = "În hipermetropie globul ocular este puțin mai scurt, focarul tinde să cadă în spatele retinei, iar lentilele convergente (biconvexe) adună razele mai devreme."
        ),
        ClinicalCase(
            patientEmoji = "👦",
            patientName = "Matei, 14 ani",
            symptoms = "„La ora de desen am încurcat creionul roșu cu cel verde și nu am văzut numărul ascuns în cercul cu buline colorate!”",
            question = "Care celule din retină funcționează diferit la Matei?",
            options = listOf(
                "Celulele cu conuri (Daltonism)",
                "Celulele cu bastonașe",
                "Procesele ciliare",
                "Mușchii extrinseci"
            ),
            correctIndex = 0,
            diagnosisNote = "Daltonismul este cauzat de lipsa sau funcționarea atipică a unor celule cu conuri sensibile la roșu sau verde."
        ),
        ClinicalCase(
            patientEmoji = "🎬",
            patientName = "Elena, 13 ani",
            symptoms = "„Am intrat direct din soarele puternic de afară în sala întunecată de cinema. În primele secunde abia distingeam scaunele!”",
            question = "Ce se întâmplă în ochiul Elenei ca să se adapteze la întuneric?",
            options = listOf(
                "Pupila se mărește (mușchii radiari) și intră în acțiune bastonașele",
                "Pupila se micșorează ca un vârf de ac și lucrează doar conurile",
                "Cristalinul devine opac",
                "Sclerotica își schimbă culoarea"
            ),
            correctIndex = 0,
            diagnosisNote = "La întuneric, irisul dilată pupila pentru a capta mai multă lumină, iar celulele cu bastonașe preiau vederea nocturnă."
        ),
        ClinicalCase(
            patientEmoji = "🚴",
            patientName = "Alex, 13 ani",
            symptoms = "„Mergeam pe bicicletă și o musculiță mi-a atins partea din față a ochiului. Am clipit instantaneu și mi-au dat lacrimile!”",
            question = "Ce structuri l-au protejat imediat pe Alex?",
            options = listOf(
                "Terminațiile nervoase din cornee + pleoapele + glandele lacrimale",
                "Pata oarbă și corpul vitros",
                "Coroida și lobul occipital",
                "Celulele cu conuri din maculă"
            ),
            correctIndex = 0,
            diagnosisNote = "Corneea este extrem de sensibilă la atingere și declanșează reflexul de clipire și lăcrimare (lacrimile spală și dezinfectează prin lizozim)."
        ),
        ClinicalCase(
            patientEmoji = "📱",
            patientName = "Sofia, 13 ani",
            symptoms = "„După două ore de privit continuu în telefon la 15 cm de față, când ridic privirea spre geam îmi simt ochii foarte obosiți.”",
            question = "Ce mușchi din interiorul ochiului a stat contractat fără pauză?",
            options = listOf(
                "Mușchiul ciliar (care menține cristalinul bombat pentru aproape)",
                "Nervul optic",
                "Sclerotica",
                "Pata galbenă"
            ),
            correctIndex = 0,
            diagnosisNote = "La privitul de aproape, mușchiul ciliar stă contractat ca să bombeze cristalinul. Regula 20-20-20 (pauză spre depărtare) îl relaxează!"
        )
    )

    val flashcards: List<Flashcard> = listOf(
        Flashcard("Cele 3 tunici (exterior → interior)", "1. Externă: Sclerotică + Cornee\n2. Medie: Coroidă + Corp ciliar + Iris\n3. Internă: Retină"),
        Flashcard("Mediile transparente (în ordine)", "Cornee → Umoare apoasă → Cristalin → Umoare vitroasă"),
        Flashcard("Conuri vs. Bastonașe", "Conuri = ziua, culori, concentrate în pata galbenă.\nBastonașe = noaptea, alb-negru, foarte sensibile la lumină slabă."),
        Flashcard("Pata galbenă vs. Pata oarbă", "Pata galbenă = claritate maximă (multe conuri).\nPata oarbă = 0 fotoreceptori (locul pe unde iese nervul optic)."),
        Flashcard("Imaginea pe retină", "Este REALĂ, MAI MICĂ și RĂSTURNATĂ.\nCreierul (lobul occipital) o întoarce drept!"),
        Flashcard("Miopie vs. Hipermetropie", "Miopie: focar înaintea retinei → lentile divergente )(\nHipermetropie: focar în spatele retinei → lentile convergente ()"),
        Flashcard("Acomodarea cristalinului", "Obiect aproape → mușchiul ciliar se contractă → cristalin BOMBAT.\nObiect departe → cristalin APLATIZAT."),
        Flashcard("Organe anexe ale ochiului", "Protecție: sprâncene, pleoape, gene, conjunctivă, glande lacrimale.\nMișcare: 6 mușchi extrinseci.")
    )

    val badges: List<BadgeDef> = listOf(
        BadgeDef("explorer_5", "🔍", "Cercetaș Optic", "Descoperă cel puțin 5 structuri ale ochiului"),
        BadgeDef("explorer_all", "👁️", "Maestru al Anatomiei", "Descoperă toate cele 14 structuri în Explorator"),
        BadgeDef("lab_scientist", "🧪", "Oftalmolog în Laborator", "Încearcă toate cele 4 experimente din Laborator"),
        BadgeDef("pinpoint_ace", "🎯", "Țintaș de Precizie", "Găsește corect 6+ structuri la „Atinge pe Ochi”"),
        BadgeDef("detective_ace", "🕵️", "Detectiv Oftalmolog", "Rezolvă corect 5+ cazuri de pacienți"),
        BadgeDef("puzzle_master", "🧩", "Arhitectul Vederii", "Rezolvă toate cele 4 secvențe din „Ordonează”"),
        BadgeDef("perfect_10", "🏆", "10 din 10!", "Răspunde corect la toate 10 întrebările din Testul Final")
    )
}
