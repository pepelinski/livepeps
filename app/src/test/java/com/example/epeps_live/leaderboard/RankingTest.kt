package com.example.epeps_live.leaderboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingTest {

    private fun e(title: String, value: Int) = LeaderboardEntry(title, value)

    @Test
    fun ranksHighestFirst() {
        val ranked = Ranking.rank(listOf(e("a", 3), e("b", 9), e("c", 5)))
        assertEquals(listOf("b", "c", "a"), ranked.map { it.second.title })
        assertEquals(listOf(1, 2, 3), ranked.map { it.first })
    }

    @Test
    fun equalValuesShareARank() {
        val ranked = Ranking.rank(listOf(e("a", 5), e("b", 5), e("c", 2)))
        assertEquals(listOf(1, 1, 3), ranked.map { it.first })
    }

    @Test
    fun ties_areOrderedByTitle() {
        val ranked = Ranking.rank(listOf(e("b", 5), e("a", 5)))
        assertEquals(listOf("a", "b"), ranked.map { it.second.title })
    }

    @Test
    fun emptyBoardGivesNoRanks() {
        assertTrue(Ranking.rank(emptyList()).isEmpty())
    }
}
