package com.srm.quiz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SRM Quiz Leaderboard System
 *
 * Flow:
 *  1. Poll /quiz/messages 10 times (poll=0 to poll=9) with 5s delay between each
 *  2. Collect all events from all polls
 *  3. Deduplicate events using (roundId + participant) as a unique key
 *  4. Aggregate total scores per participant
 *  5. Sort leaderboard by totalScore descending
 *  6. POST /quiz/submit with the final leaderboard (only once)
 */
@SpringBootApplication
public class QuizLeaderboardApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuizLeaderboardApplication.class, args);
    }
}
