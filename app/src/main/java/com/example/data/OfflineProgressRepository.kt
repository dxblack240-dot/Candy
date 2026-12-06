package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.BoosterType
import com.example.game.ProgressSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

private val Context.sugarPopDataStore: DataStore<Preferences> by preferencesDataStore(name = "sugar_pop_offline")

class OfflineProgressRepository(private val context: Context) {

  private object Keys {
    val HIGHEST_UNLOCKED = intPreferencesKey("highest_unlocked_level")
    val BEST_SCORE = intPreferencesKey("best_score")
    val INFINITY_BEST_WAVE = intPreferencesKey("infinity_best_wave")
    val INFINITY_BEST_SCORE = intPreferencesKey("infinity_best_score")
    val LEVEL_STARS = stringPreferencesKey("level_stars_map")
    val LEVEL_SCORES = stringPreferencesKey("level_scores_map")
    val HAMMER_COUNT = intPreferencesKey("hammer_count")
    val SHUFFLE_COUNT = intPreferencesKey("shuffle_count")
    val BOMB_COUNT = intPreferencesKey("bomb_count")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
  }

  val progressFlow: Flow<ProgressSummary> = context.sugarPopDataStore.data.map { prefs ->
    val starsMap = decodeIntMap(prefs[Keys.LEVEL_STARS].orEmpty())
    val scoresMap = decodeIntMap(prefs[Keys.LEVEL_SCORES].orEmpty())
    ProgressSummary(
      highestUnlockedLevel = prefs[Keys.HIGHEST_UNLOCKED] ?: 1,
      totalStars = starsMap.values.sum(),
      bestScore = prefs[Keys.BEST_SCORE] ?: 0,
      infinityBestWave = prefs[Keys.INFINITY_BEST_WAVE] ?: 1,
      infinityBestScore = prefs[Keys.INFINITY_BEST_SCORE] ?: 0,
      levelStars = starsMap,
      levelHighScores = scoresMap,
      hammerCount = prefs[Keys.HAMMER_COUNT] ?: 3,
      shuffleCount = prefs[Keys.SHUFFLE_COUNT] ?: 3,
      bombCount = prefs[Keys.BOMB_COUNT] ?: 2,
      soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
      hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
    )
  }

  suspend fun recordLevelWin(
    levelNumber: Int,
    score: Int,
    starsEarned: Int,
  ) {
    context.sugarPopDataStore.edit { prefs ->
      val currentHighest = prefs[Keys.HIGHEST_UNLOCKED] ?: 1
      if (levelNumber >= currentHighest) {
        prefs[Keys.HIGHEST_UNLOCKED] = levelNumber + 1
      }
      val prevBest = prefs[Keys.BEST_SCORE] ?: 0
      if (score > prevBest) {
        prefs[Keys.BEST_SCORE] = score
      }

      val starsMap = decodeIntMap(prefs[Keys.LEVEL_STARS].orEmpty()).toMutableMap()
      val prevStars = starsMap[levelNumber] ?: 0
      if (starsEarned > prevStars) {
        starsMap[levelNumber] = starsEarned
      }
      prefs[Keys.LEVEL_STARS] = encodeIntMap(starsMap)

      val scoresMap = decodeIntMap(prefs[Keys.LEVEL_SCORES].orEmpty()).toMutableMap()
      val prevLevelScore = scoresMap[levelNumber] ?: 0
      if (score > prevLevelScore) {
        scoresMap[levelNumber] = score
      }
      prefs[Keys.LEVEL_SCORES] = encodeIntMap(scoresMap)

      // Reward a booster on every 3-star win or milestone level (every 3 levels)
      if (starsEarned == 3 || levelNumber % 3 == 0) {
        when (levelNumber % 3) {
          0 -> prefs[Keys.HAMMER_COUNT] = (prefs[Keys.HAMMER_COUNT] ?: 3) + 1
          1 -> prefs[Keys.SHUFFLE_COUNT] = (prefs[Keys.SHUFFLE_COUNT] ?: 3) + 1
          else -> prefs[Keys.BOMB_COUNT] = (prefs[Keys.BOMB_COUNT] ?: 2) + 1
        }
      }
    }
  }

  suspend fun recordInfinityResult(wave: Int, score: Int) {
    context.sugarPopDataStore.edit { prefs ->
      val prevWave = prefs[Keys.INFINITY_BEST_WAVE] ?: 1
      val prevScore = prefs[Keys.INFINITY_BEST_SCORE] ?: 0
      val prevBest = prefs[Keys.BEST_SCORE] ?: 0
      prefs[Keys.INFINITY_BEST_WAVE] = max(prevWave, wave)
      prefs[Keys.INFINITY_BEST_SCORE] = max(prevScore, score)
      prefs[Keys.BEST_SCORE] = max(prevBest, score)
    }
  }

  suspend fun consumeBooster(type: BoosterType): Boolean {
    var consumed = false
    context.sugarPopDataStore.edit { prefs ->
      val key = when (type) {
        BoosterType.HAMMER -> Keys.HAMMER_COUNT
        BoosterType.SHUFFLE -> Keys.SHUFFLE_COUNT
        BoosterType.COLOR_BOMB -> Keys.BOMB_COUNT
      }
      val defaultCount = if (type == BoosterType.COLOR_BOMB) 2 else 3
      val current = prefs[key] ?: defaultCount
      if (current > 0) {
        prefs[key] = current - 1
        consumed = true
      }
    }
    return consumed
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.sugarPopDataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = enabled
    }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.sugarPopDataStore.edit { prefs ->
      prefs[Keys.HAPTICS_ENABLED] = enabled
    }
  }

  private fun decodeIntMap(raw: String): Map<Int, Int> {
    if (raw.isBlank()) return emptyMap()
    val result = mutableMapOf<Int, Int>()
    for (entry in raw.split(',')) {
      val parts = entry.split(':')
      if (parts.size == 2) {
        val k = parts[0].toIntOrNull()
        val v = parts[1].toIntOrNull()
        if (k != null && v != null) result[k] = v
      }
    }
    return result
  }

  private fun encodeIntMap(map: Map<Int, Int>): String =
    map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
}
