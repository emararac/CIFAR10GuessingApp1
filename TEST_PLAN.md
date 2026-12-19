# AI edition test plan
- Open the home screen and start each difficulty. Check 4/6/10 options.
- Before guessing no AI prediction should be visible.
- After guessing check actual label, feedback, top 3 AI results, and model name.
- k-NN vote shares occur in 20% steps; CNN confidence is a model score.
- Next is disabled until the prediction finishes; verify no duplicate points.
- Rotate after guessing; ensure same question, choices, score, and streak.
- Finish a full round; compare user and AI counts, then play again.
- Review missed images, reset progress and test dark mode.
- If CNN file installed, check it runs instead of k-NN. Remove or replace with an invalid file and verify fallback.
- Test offline after install (airplane mode). Check compact and landscape screens; small screens may need portrait for the quiz.

## Version 3 additions: extra checks
Look and feel
- [ ] No emoji anywhere. Light and dark mode both readable (green accent, paper or green-black background).
- [ ] Home on a small phone: cards are not cut off, category bars and badge tiles line up.

Scoring and help
- [ ] Answer correctly in under 5 seconds: card says "+3 quick answer". Wait 6+ seconds: no quick bonus.
- [ ] 3 correct in a row: card says "+5 streak". A wrong answer resets Streak to 0.
- [ ] Hint and 50/50 each lower the points by 5 (never below 0). 50/50 can be used once per round; button says "50/50 used" afterwards.
- [ ] 50/50 leaves the correct answer in the list: Easy 4 -> 3 choices, Normal 6 -> 4, Hard 10 -> 6.
- [ ] Header pills show Score, Streak, and "You n : n AI" (updates after pressing Next).
- [ ] Correct answer: image pops. Wrong answer: image shakes. Result cards fade in. No animation after rotating.

Saving and stats
- [ ] Home "By category": a category shows a dash until played, then a percent. Reset progress clears it.
- [ ] Finish a round: "First Round" badge shows EARNED on Home and appears once in the dialog. Play again: not announced twice.
- [ ] Get 10/10: "Perfect Round" badge. Reach 5 in a row: "On a Roll". Beat the AI: "Machine Beater". 7+ correct on Hard: "Hard Mode Hero".
- [ ] Rotate while the final dialog is open: record on Home goes up by exactly 1; the dialog still shows "Badge earned" and "New best score".
- [ ] Rank changes after your best score passes 60, 120 and 180.

Practice mode
- [ ] Review screen: "Practice these images" is disabled when the list is empty.
- [ ] Start practice: header says "PRACTICE n OF m", only previously missed images appear, max 10.
- [ ] Correct answers disappear from the review list when you return. Scores, badges, category stats and AI record are unchanged by practice.
- [ ] Rotating during practice keeps the same question.
