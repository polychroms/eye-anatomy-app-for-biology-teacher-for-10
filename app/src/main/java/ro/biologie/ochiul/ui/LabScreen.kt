package ro.biologie.ochiul.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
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
    private val btnPupilFlash: MaterialButton = root.findViewById(R.id.btnPupilFlash)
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
    private val chipGroupBlindStyle: ChipGroup = root.findViewById(R.id.chipGroupBlindStyle)
    private val sliderBlindSpot: Slider = root.findViewById(R.id.sliderBlindSpot)
    private val btnBlindAuto: MaterialButton = root.findViewById(R.id.btnBlindAuto)
    private val btnBlindFound: MaterialButton = root.findViewById(R.id.btnBlindFound)
    private var blindAnimator: ValueAnimator? = null

    // Lab 4: Photoreceptors
    private val photoreceptorView: PhotoreceptorView = root.findViewById(R.id.photoreceptorView)
    private val chipGroupPhotoMode: ChipGroup = root.findViewById(R.id.chipGroupPhotoMode)
    private val chipGroupIshiharaPlate: ChipGroup = root.findViewById(R.id.chipGroupIshiharaPlate)
    private val tvPhotoExplain: TextView = root.findViewById(R.id.tvPhotoExplain)

    init {
        setupSwitcher()
        setupPupilLab()
        setupOpticsLab()
        setupBlindSpotLab()
        setupPhotoLab()
    }

    fun onHidden() {
        stopBlindAnimator()
    }

    private fun stopBlindAnimator() {
        blindAnimator?.cancel()
        blindAnimator = null
        btnBlindAuto.text = "▶ Mișcă automat"
    }

    private fun setupSwitcher() {
        chipGroupLabs.setOnCheckedStateChangeListener { _, checkedIds ->
            stopBlindAnimator()
            val id = checkedIds.firstOrNull() ?: R.id.chipLabPupil
            cardLabPupil.visibility = if (id == R.id.chipLabPupil) View.VISIBLE else View.GONE
            cardLabOptics.visibility = if (id == R.id.chipLabOptics) View.VISIBLE else View.GONE
            cardLabBlindSpot.visibility = if (id == R.id.chipLabBlindSpot) View.VISIBLE else View.GONE
            cardLabColor.visibility = if (id == R.id.chipLabColor) View.VISIBLE else View.GONE
        }
    }

    private fun setupPupilLab() {
        updatePupilReadout(sliderLight.value)
        btnPupilFlash.setOnClickListener { pupilSimView.triggerFlash() }
        pupilSimView.onFlashTriggered = {
            tvPupilExplain.text =
                "📸 Reflex fotomotor! La bliț puternic, mușchii CIRCULARI ai irisului strâng rapid pupila (mioză) în ~0,2 secunde ca să apere retina, apoi pupila revine treptat!"
            if (store.markLabCompleted("pupil")) onProgressChanged()
        }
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
            if (store.markLabCompleted("pupil")) onProgressChanged()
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
            else -> "Irisul reglează automat diametrul pupilei ca diafragma unui aparat foto. Mișcă cursorul sau apasă pe ochi pentru un test cu bliț!"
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
                "Acomodare pentru APROAPE: mușchiul ciliar se contractă, iar cristalinul se BOMBEAZĂ pentru a păstra scrisul „A B C 10” clar pe retină."
            } else {
                "Acomodare pentru DEPARTE: mușchiul ciliar se relaxează, iar cristalinul se APLATIZEAZĂ pentru a focaliza clar pe retină."
            }
            EyeDefect.MIOPIE -> if (glasses) {
                "Ochelari cu lentilă DIVERGENTĂ (biconcavă): razele sunt ușor depărtate înainte să intre în ochi, iar tabla „A B C 10” devine din nou CLARĂ!"
            } else {
                "MIOPIE: globul ocular este prea alungit sau cristalinul prea bombat. Focarul cade ÎNAINTEA retinei — vezi în ceață la distanță! Activează ochelarii!"
            }
            EyeDefect.HIPERMETROPIE -> if (glasses) {
                "Ochelari cu lentilă CONVERGENTĂ (biconvexă): razele sunt adunate mai devreme, mutând focarul din spatele retinei exact pe retină!"
            } else {
                "HIPERMETROPIE: globul ocular este prea scurt. Razele ar focaliza ÎN SPATELE retinei — scrisul de aproape apare neclar! Activează ochelarii!"
            }
        }
    }

    private fun setupBlindSpotLab() {
        chipGroupBlindStyle.setOnCheckedStateChangeListener { _, checkedIds ->
            blindSpotView.targetStyle = when (checkedIds.firstOrNull()) {
                R.id.chipBlindLine -> BlindSpotView.TargetStyle.BROKEN_LINE
                else -> BlindSpotView.TargetStyle.SUN
            }
            if (store.markLabCompleted("blind_spot")) onProgressChanged()
        }
        sliderBlindSpot.addOnChangeListener { _, value, fromUser ->
            if (fromUser && blindAnimator?.isRunning == true) {
                stopBlindAnimator()
            }
            blindSpotView.dotProgress01 = value
        }
        btnBlindAuto.setOnClickListener {
            if (blindAnimator?.isRunning == true) {
                stopBlindAnimator()
                return@setOnClickListener
            }
            btnBlindAuto.text = "⏹ Oprește"
            blindAnimator = ValueAnimator.ofFloat(0.05f, 0.95f).apply {
                duration = 4800L
                repeatCount = 1
                repeatMode = ValueAnimator.REVERSE
                addUpdateListener { anim ->
                    val v = (anim.animatedValue as Float).coerceIn(0f, 1f)
                    sliderBlindSpot.value = v
                    blindSpotView.dotProgress01 = v
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        btnBlindAuto.text = "▶ Mișcă automat"
                    }
                })
                start()
            }
        }
        btnBlindFound.setOnClickListener {
            if (store.markLabCompleted("blind_spot")) onProgressChanged()
            btnBlindFound.text = "✓ Experiment complet!"
        }
    }

    private fun setupPhotoLab() {
        updatePhotoText()
        chipGroupPhotoMode.setOnCheckedStateChangeListener { _, checkedIds ->
            photoreceptorView.mode = when (checkedIds.firstOrNull()) {
                R.id.chipPhotoNight -> PhotoreceptorView.Mode.NIGHT_RODS
                R.id.chipPhotoDalton -> PhotoreceptorView.Mode.DALTONISM
                else -> PhotoreceptorView.Mode.DAY_CONES
            }
            updatePhotoText()
            if (store.markLabCompleted("photoreceptors")) onProgressChanged()
        }
        chipGroupIshiharaPlate.setOnCheckedStateChangeListener { _, checkedIds ->
            photoreceptorView.plate = when (checkedIds.firstOrNull()) {
                R.id.chipPlate42 -> PhotoreceptorView.Plate.PLATE_42
                R.id.chipPlate12 -> PhotoreceptorView.Plate.PLATE_12
                else -> PhotoreceptorView.Plate.PLATE_74
            }
            updatePhotoText()
            if (store.markLabCompleted("photoreceptors")) onProgressChanged()
        }
    }

    private fun updatePhotoText() {
        val mode = photoreceptorView.mode
        val plate = photoreceptorView.plate
        tvPhotoExplain.text = when {
            plate.isControlPlate && mode == PhotoreceptorView.Mode.DALTONISM ->
                "PLANȘA DE CONTROL „12”: Are contrast albastru-portocaliu puternic, așa că ESTE VIZIBILĂ chiar și pentru persoanele cu daltonism roșu-verde!"
            mode == PhotoreceptorView.Mode.DAY_CONES ->
                "ZIUA: Celulele cu CONURI (roșu, verde, albastru) sunt active! Citești clar numărul „${plate.digits}” din cercul cu buline."
            mode == PhotoreceptorView.Mode.NIGHT_RODS ->
                "NOAPTEA: Conurile nu au destulă lumină. Celulele cu BASTONAȘE preiau vederea — distingi luminozitatea, dar totul pare în nuanțe de gri!"
            else ->
                "DALTONISM (roșu-verde): Conurile pentru roșu/verde confundă nuanțele apropiate, iar numărul „${plate.digits}” devine aproape imposibil de distins!"
        }
    }
}
