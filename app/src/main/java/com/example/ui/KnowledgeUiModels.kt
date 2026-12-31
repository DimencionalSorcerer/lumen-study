package com.example.ui

import com.example.data.DeckCardSortOrder
import com.example.data.DeckEntity
import com.example.data.FeynmanTopicEntity
import com.example.data.FlashcardEntity

/** UI state for the Deck Explorer / Detail screen. */
sealed interface DeckDetailUiState {
    data object Idle : DeckDetailUiState
    data object Loading : DeckDetailUiState
    data class Error(val message: String) : DeckDetailUiState
    data class Ready(
        val deck: DeckEntity,
        val subjectName: String,
        val totalCardsInDeck: Int,
        val dueCardsInDeck: Int,
        val box1: Int,
        val box2: Int,
        val box3: Int,
        val searchQuery: String,
        val sortOrder: DeckCardSortOrder,
        val cards: List<FlashcardEntity>,
        val linkedTopicsCount: Int
    ) : DeckDetailUiState
}

data class DeckSearchHit(
    val deck: DeckEntity,
    val subjectName: String,
    val cardCount: Int
)

data class FlashcardSearchHit(
    val card: FlashcardEntity,
    val deckName: String,
    val subjectName: String
)

data class TopicSearchHit(
    val topic: FeynmanTopicEntity,
    val deckName: String?,
    val subjectName: String,
    val keyPointsCount: Int
)

/** UI state for offline Global Search backed by Room SQL queries. */
sealed interface SearchUiState {
    data object EmptyQuery : SearchUiState
    data object Loading : SearchUiState
    data class Error(val message: String) : SearchUiState
    data class NoResults(val query: String) : SearchUiState
    data class Results(
        val query: String,
        val decks: List<DeckSearchHit>,
        val flashcards: List<FlashcardSearchHit>,
        val topics: List<TopicSearchHit>
    ) : SearchUiState {
        val totalCount: Int get() = decks.size + flashcards.size + topics.size
    }
}
