package com.talkground.ipanalyzer.data

import kotlin.random.Random

data class ProfileReport(
    val username: String,
    val followers: Int,
    val following: Int,
    val posts: Int,
    val engagementRate: Double,
    val weeklyLikes: List<Int>
)

/** Generates made-up numbers on the device. No network, no Instagram access. */
class DemoRepository {
    fun report(username: String): ProfileReport {
        val r = Random(username.hashCode())
        return ProfileReport(
            username = username,
            followers = r.nextInt(800, 50_000),
            following = r.nextInt(100, 2_000),
            posts = r.nextInt(12, 600),
            engagementRate = r.nextInt(12, 85) / 10.0,
            weeklyLikes = List(7) { r.nextInt(40, 900) }
        )
    }
}
