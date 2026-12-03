package ro.biologie.ochiul.ui

import android.animation.ValueAnimator
import android.view.View
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.EyeDefect
import ro.biologie.ochiul.data.OpticsLogic
import ro.biologie.ochiul.data.ProgressStore
import ro.biologie.ochiul.views.BlindSpotView
import ro.biologie.ochiul.views.OpticsSimulatorView
import ro.biologie.ochiul.views.PhotoreceptorView
import ro.biologie.ochiul.views.PupilSimulatorView
import java.util.Locale

class LabScreen(
    private val root: View,
    private val store: ProgressStore,
    private val onProgressChanged: () -> Unit
) {
    private val chipGroupLabs: ChipGroup = root.findViewById(R.id.chipGroupLabs)
    private val cardLabPupil: MaterialCardView = root.findViewById(R.id.cardLabPupil)
    private val cardLabOptics: MaterialCardView = root.findViewById(R.id.cardLabOptics)
    private val cardLabBlindSpot: MaterialCardView = root.findViewById(R.id.cardLabBlindSpot)
    private val cardLabColor: MaterialCardView = root.findViewById(R.id.cardLabColor)

    // Lab 1: Pupil
    private val pupilSimView: PupilSimulatorView = root.findViewById(R.id.pupilSimView)
    private val sliderLight: Slider = root.findViewById(R.id.sliderLight)
    private val tvPupilMetrics: TextView = root.findViewById(R.id.tvPupilMetrics)
    private val tvPupilExplain: TextView = root.findViewById(R.id.tvPupilExplain)
    private val chipGroupIrisColor: ChipGroup = root.findViewById(R.id.chipGroupIrisColor)

    // Lab 2: Optics
    private val opticsSimView: OpticsSimulatorView = root.findViewById(R.id.opticsSimView)
    private val chipGroupDefect: ChipGroup = root.findViewById(R.id.chipGroupDefect)
    private val sliderDistance: Slider = root.findViewById(R.id.sliderDistance)
    private val switchGlasses: MaterialSwitch = root.findViewById(R.id.switchGlasses)
    private val tvOpticsExplain: TextView = root.findViewById(R.id.tvOpticsExplain)

    // Lab 3: Blind Spot
    private val blindSpotView: BlindSpotView = root.findViewById(R.id.blindSpotView)
    private val sliderBlindSpot: Slider = root.findViewById(R.id.sliderBlindSpot)
    private val btnBlindAuto: MaterialButton = root.findViewById(R.id.btnBlindAuto)
    private val btnBlindFound: MaterialButton = root.findViewById(R.id.btnBlindFound)
    private var blindAnimator: ValueAnimator? = null

    // Lab 4: Photoreceptors
    private val photoreceptorView: PhotoreceptorView = root.findViewById(R.id.photoreceptorView)
    private val chipGroupPhotoMode: ChipGroup = root.findViewById(R.id.chipGroupPhotoMode)
    private val tvPhotoExplain: TextView = root.findViewById(R.id.tvPhotoExplain)

    init {
        setupSwitcher()
        setupPupilLab()
        setupOpticsLab()
        setupBlindSpotLab()
        setupPhotoLab()
    }

    private fun setupSwitcher() {
        chipGroupLabs.setOnCheckedStateChangeListener { _, checkedIds ->
            blindAnimator?.cancel()
            val id = checkedIds.firstOrNull() ?: R.id.chipLabPupil
            cardLabPupil.visibility = if (id == R.id.chipLabPupil) View.VISIBLE else View.GONE
            cardLabOptics.visibility = if (id == R.id.chipLabOptics) View.VISIBLE else View.GONE
            cardLabBlindSpot.visibility = if (id == R.id.chipLabBlindSpot) View.VISIBLE else View.GONE
            cardLabColor.visibility = if (id == R.id.chipLabColor) View.VISIBLE else View.GONE
        }
    }

    private fun setupPupilLab() {
        updatePupilReadout(sliderLight.value)
        sliderLight.addOnChangeListener { _, value, fromUser ->
            pupilSimView.brightness01 = value
            updatePupilReadout(value)
            if (fromUser && store.markLabCompleted("pupil")) onProgressChanged()
        }
        chipGroupIrisColor.setOnCheckedStateChangeListener { _, checkedIds ->
            pupilSimView.irisColor = when (checkedIds.firstOrNull()) {
                R.id.chipIrisBrown -> 0xFF78350F.toInt()
                R.id.chipIrisGreen -> 0xFF15803D.toInt()
                R.id.chipIrisAmber -> 0xFFD97706.toInt()
                else -> 0xFF0EA5E9.toInt()
            }
        }
    }

    private fun updatePupilReadout(brightness: Float) {
        val mm = OpticsLogic.pupilDiameterMm(brightness)
        val lightText = when {
            brightness < 0.30f -> "Întuneric"
            brightness > 0.72f -> "Lumină puternică"
            else -> "Lumină medie"
        }
        tvPupilMetrics.text = String.format(
            Locale.US,
            "%s • Diametru pupilă: %.1f mm",
            lightText,
            mm
        )
        tvPupilExplain.text = when {
            brightness < 0.30f -> "La întuneric, mușchii RADIARI ai irisului se contractă și dilată pupila (midriază) ca să lase cât mai multă lumină să ajungă pe retină."
            brightness > 0.72f -> "La lumină puternică, mușchii CIRCULARI ai irisului se contractă și micșorează pupila (mioză) pentru a proteja celulele fotoreceptoare din retină."
            else -> "Irisul reglează automat diametrul pupilei ca diafragma unui aparat foto. Mișcă cursorul spre stânga sau dreapta!"
        }
    }

    private fun setupOpticsLab() {
        updateOpticsExplanation()
        chipGroupDefect.setOnCheckedStateChangeListener { _, checkedIds ->
            val defect = when (checkedIds.firstOrNull()) {
                R.id.chipDefectMyopia -> EyeDefect.MIOPIE
                R.id.chipDefectHyperopia -> EyeDefect.HIPERMETROPIE
                else -> EyeDefect.NORMAL
            }
            opticsSimView.defect = defect
            switchGlasses.isEnabled = defect != EyeDefect.NORMAL
            if (defect == EyeDefect.NORMAL) switchGlasses.isChecked = false
            updateOpticsExplanation()
            if (store.markLabCompleted("optics")) onProgressChanged()
        }
        sliderDistance.addOnChangeListener { _, value, fromUser ->
            opticsSimView.nearFactor01 = value
            updateOpticsExplanation()
            if (fromUser && store.markLabCompleted("optics")) onProgressChanged()
        }
        switchGlasses.setOnCheckedChangeListener { _, checked ->
            opticsSimView.glassesOn = checked
            updateOpticsExplanation()
            if (store.markLabCompleted("optics")) onProgressChanged()
        }
        switchGlasses.isEnabled = false
    }

    private fun updateOpticsExplanation() {
        val defect = opticsSimView.defect
        val glasses = opticsSimView.glassesOn
        val near = opticsSimView.nearFactor01
        tvOpticsExplain.text = when (defect) {
            EyeDefect.NORMAL -> if (near > 0.6f) {
                "Acomodare pentru APROAPE: mușchiul ciliar se contractă, iar cristalinul se BOMBEAZĂ pentru a aduce focarul exact pe retină."
            } else {
                "Acomodare pentru DEPARTE: mușchiul ciliar se relaxează, iar cristalinul se APLATIZEAZĂ pentru a focaliza clar pe retină."
            }
            EyeDefect.MIOPIE -> if (glasses) {
                "Ochelari cu lentilă DIVERGENTĂ (biconcavă): razele sunt ușor depărtate înainte să intre în ochi, așa că imaginea se formează acum CLAR pe retină!"
            } else {
                "MIOPIE: globul ocular este prea alungit sau cristalinul prea bombat. Imaginea se formează ÎNAINTEA retinei — vezi neclar la distanță! Activează ochelarii!"
            }
            EyeDefect.HIPERMETROPIE -> if (glasses) {
                "Ochelari cu lentilă CONVERGENTĂ (biconvexă): razele sunt adunate mai devreme, mutând focarul din spatele retinei exact pe retină!"
            } else {
                "HIPERMETROPIE: globul ocular este prea scurt. Razele ar focaliza ÎN SPATELE retinei — obosești repede când citești de aproape! Activează ochelarii!"
            }
        }
    }

    private fun setupBlindSpotLab() {
        sliderBlindSpot.addOnChangeListener { _, value, _ ->
            blindSpotView.dotProgress01 = value
        }
        btnBlindAuto.setOnClickListener {
            blindAnimator?.cancel()
            blindAnimator = ValueAnimator.ofFloat(0.05f, 0.95f).apply {
                duration = 5500L
                addUpdateListener { anim ->
                    val v = anim.animatedValue as Float
                    sliderBlindSpot.value = v
                    blindSpotView.dotProgress01 = v
                }
                start()
            }
        }
        btnBlindFound.setOnClickListener {
            val newly = store.markLabCompleted("blind_spot")
            if (newly) {
                onProgressChanged()
                btnBlindFound.text = "✓ Descoperit (+25 XP)!"
            } else {
                btnBlindFound.text = "✓ Experiment complet!"
            }
        }
    }

    private fun setupPhotoLab() {
        updatePhotoText(PhotoreceptorView.Mode.DAY_CONES)
        chipGroupPhotoMode.setOnCheckedStateChangeListener { _, checkedIds ->
            val mode = when (checkedIds.firstOrNull()) {
                R.id.chipPhotoNight -> PhotoreceptorView.Mode.NIGHT_RODS
                R.id.chipPhotoDalton -> PhotoreceptorView.Mode.DALTONISM
                else -> PhotoreceptorView.Mode.DAY_CONES
            }
            photoreceptorView.mode = mode
            updatePhotoText(mode)
            if (store.markLabCompleted("photoreceptors")) onProgressChanged()
        }
    }

    private fun updatePhotoText(mode: PhotoreceptorView.Mode) {
        tvPhotoExplain.text = when (mode) {
            PhotoreceptorView.Mode.DAY_CONES -> "ZIUA: Celulele cu CONURI (roșu, verde, albastru) sunt active! Citești ușor numărul „74” format din buline roșii-portocalii pe fond verde."
            PhotoreceptorView.Mode.NIGHT_RODS -> "NOAPTEA: Conurile nu au destulă lumină și „dorm”. Celulele cu BASTONAȘE preiau controlul — vezi contururile foarte bine, dar în nuanțe de gri!"
            PhotoreceptorView.Mode.DALTONISM -> "DALTONISM (roșu-verde): Dacă unele conuri lipsesc sau nu funcționează corect, roșul și verdele par aproape identice, iar numărul „74” devine invizibil!"
        }
    }
}
