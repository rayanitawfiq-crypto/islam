package com.example.ui.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.learn.LearnRepository
import com.example.domain.learn.LearnCatalog
import com.example.domain.learn.LearnQuizQuestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuizSessionState(
    val questions: List<LearnQuizQuestion> = LearnCatalog.generateQuiz(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctCount: Int = 0,
    val isFinished: Boolean = false
)

data class LearnUiState(
    val completedIds: Set<String> = emptySet(),
    val bestQuizPercent: Int = 0,
    val quiz: QuizSessionState = QuizSessionState()
) {
    val completedCount: Int
        get() = completedIds.count { it != LearnRepository.QUIZ_HIGH_SCORE_KEY }
}

class LearnViewModel(
    private val learnRepo: LearnRepository
) : ViewModel() {

    private val _quiz = MutableStateFlow(QuizSessionState())

    val uiState: StateFlow<LearnUiState> = combine(
        learnRepo.observeProgress(),
        _quiz
    ) { rows, quizState ->
        val completed = rows.filter { it.completed }.map { it.lessonId }.toSet()
        val best = rows.firstOrNull { it.lessonId == LearnRepository.QUIZ_HIGH_SCORE_KEY }?.bestQuizPercent ?: 0
        LearnUiState(
            completedIds = completed,
            bestQuizPercent = best,
            quiz = quizState
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LearnUiState())

    fun toggleLessonCompleted(lessonId: String, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            learnRepo.setLessonCompleted(lessonId, !currentlyCompleted)
        }
    }

    fun playSound(rawResName: String, arabicText: String) {
        learnRepo.playPronunciation(rawResName, arabicText)
    }

    fun selectQuizOption(optionIndex: Int) {
        val q = _quiz.value
        if (q.selectedOptionIndex != null || q.isFinished) return
        val currentQuestion = q.questions.getOrNull(q.currentIndex) ?: return
        val isCorrect = optionIndex == currentQuestion.correctIndex
        _quiz.value = q.copy(
            selectedOptionIndex = optionIndex,
            correctCount = if (isCorrect) q.correctCount + 1 else q.correctCount
        )
    }

    fun nextQuizQuestion() {
        val q = _quiz.value
        if (q.currentIndex + 1 >= q.questions.size) {
            val percent = if (q.questions.isNotEmpty()) {
                (q.correctCount * 100) / q.questions.size
            } else 0
            _quiz.value = q.copy(isFinished = true)
            viewModelScope.launch {
                learnRepo.saveQuizScore(percent, uiState.value.bestQuizPercent)
            }
        } else {
            _quiz.value = q.copy(
                currentIndex = q.currentIndex + 1,
                selectedOptionIndex = null
            )
        }
    }

    fun restartQuiz() {
        _quiz.value = QuizSessionState(questions = LearnCatalog.generateQuiz())
    }

    override fun onCleared() {
        learnRepo.releaseAudio()
        super.onCleared()
    }
}
