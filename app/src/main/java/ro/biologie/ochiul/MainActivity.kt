package ro.biologie.ochiul

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.progressindicator.LinearProgressIndicator
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.ProgressStore
import ro.biologie.ochiul.ui.ExploreScreen
import ro.biologie.ochiul.ui.GuideScreen
import ro.biologie.ochiul.ui.LabScreen
import ro.biologie.ochiul.ui.QuizScreen

class MainActivity : AppCompatActivity() {

    private lateinit var store: ProgressStore
    private lateinit var tvHeaderProgress: TextView
    private lateinit var headerProgressBar: LinearProgressIndicator

    private lateinit var exploreView: View
    private lateinit var labView: View
    private lateinit var quizView: View
    private lateinit var guideView: View

    private lateinit var exploreScreen: ExploreScreen
    private lateinit var labScreen: LabScreen
    private lateinit var quizScreen: QuizScreen
    private lateinit var guideScreen: GuideScreen

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = ProgressStore()
        tvHeaderProgress = findViewById(R.id.tvHeaderProgress)
        headerProgressBar = findViewById(R.id.headerProgressBar)
        headerProgressBar.max = EyeData.parts.size

        exploreView = findViewById(R.id.includeExplore)
        labView = findViewById(R.id.includeLab)
        quizView = findViewById(R.id.includeQuiz)
        guideView = findViewById(R.id.includeGuide)

        exploreScreen = ExploreScreen(exploreView, store) { refreshHeader() }
        labScreen = LabScreen(labView, store) { refreshHeader() }
        quizScreen = QuizScreen(quizView, store) { refreshHeader() }
        guideScreen = GuideScreen(guideView, store) {
            refreshHeader()
            exploreScreen.refresh()
            quizScreen.refreshSummary()
        }

        val bottomNav: BottomNavigationView = findViewById(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId != R.id.tab_lab) labScreen.onHidden()
            if (item.itemId != R.id.tab_quiz) quizScreen.onHidden()

            exploreView.visibility = if (item.itemId == R.id.tab_explore) View.VISIBLE else View.GONE
            labView.visibility = if (item.itemId == R.id.tab_lab) View.VISIBLE else View.GONE
            quizView.visibility = if (item.itemId == R.id.tab_quiz) View.VISIBLE else View.GONE
            guideView.visibility = if (item.itemId == R.id.tab_guide) View.VISIBLE else View.GONE

            when (item.itemId) {
                R.id.tab_explore -> exploreScreen.refresh()
                R.id.tab_quiz -> quizScreen.refreshSummary()
                R.id.tab_guide -> guideScreen.refresh()
            }
            true
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (quizView.visibility == View.VISIBLE && quizScreen.isInsideGame()) {
                    quizScreen.returnToMenu()
                } else if (bottomNav.selectedItemId != R.id.tab_explore) {
                    bottomNav.selectedItemId = R.id.tab_explore
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        refreshHeader()
    }

    override fun onPause() {
        labScreen.onHidden()
        quizScreen.onHidden()
        super.onPause()
    }

    private fun refreshHeader() {
        val count = store.discoveredParts().size
        tvHeaderProgress.text = "$count / ${EyeData.parts.size} structuri"
        headerProgressBar.setProgressCompat(count, true)
    }
}
