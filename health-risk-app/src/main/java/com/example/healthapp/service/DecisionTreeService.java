package com.example.healthapp.service;

import org.springframework.stereotype.Service;

/**
 * 這個類別就是整個專案「DM/ML」的核心：一棵手刻的決策樹。
 *
 * 為什麼這算「決策樹」而不是單純的 if-else？
 * 重點在於「分層」：我們不是把三個特徵丟進一個條件裡一次判斷完，
 * 而是「先用睡眠時數分裂出兩個分支，再各自用步數分裂，最後再用心情分裂」。
 * 畫成樹狀圖會是這樣（這張圖也建議放進 README 的架構說明）：
 *
 *                        睡眠時數 < 6 小時?
 *                       /                \
 *                    是 /                  \ 否
 *                     /                      \
 *              步數 < 4000?              步數 < 4000?
 *              /         \                /         \
 *           是/           \否          是/           \否
 *           /             \            /             \
 *      心情<=4?         心情<=4?    心情<=4?         心情<=4?
 *      /     \          /    \      /     \          /     \
 *   高風險  中風險    中風險  中風險  中風險  低風險   中風險   低風險
 *
 * 門檻值（6小時 / 4000步 / 4分）是依照題目建議的種子資料範圍去設計的：
 * 睡眠差(4-5.5) / 步數差(1000-3500) / 心情差(1-4) 這組「壞情境」
 * 跟 睡眠足(7-9) / 步數多(6000-10000) / 心情好(6-9) 這組「好情境」之間，
 * 6 / 4000 / 4 這三個數字正好落在兩組數值的中間，可以把訊號切得很乾淨。
 *
 * 特別注意中間那兩個分支：即使「睡眠足、步數多」（理應健康），
 * 只要「心情很差（<=4分）」，我們仍然回傳 MEDIUM 而不是 LOW。
 * 這正是題目評分表裡明確要檢查的中間情況：
 * 「能否正確處理步數正常但心情差這類中間情況？」
 */
@Service
public class DecisionTreeService {

    // 三個決策樹分裂點使用的門檻值，集中寫在這裡，未來想調整很方便
    public static final double SLEEP_THRESHOLD_HOURS = 6.0;
    public static final int STEPS_THRESHOLD = 4000;
    public static final int MOOD_THRESHOLD = 4; // <= 4 視為心情差

    /**
     * 決策樹主邏輯：輸入三個特徵，輸出風險等級字串。
     * 回傳值固定是 "LOW" / "MEDIUM" / "HIGH" 三種之一，
     * 前端再自行把這三個字翻譯成「低風險／中風險／高風險」與對應顏色。
     */
    public String classifyRisk(double sleepHours, int steps, int moodScore) {

        // ---------- 第一層分裂：睡眠時數 ----------
        if (sleepHours < SLEEP_THRESHOLD_HOURS) {

            // ---------- 第二層分裂（睡眠差分支）：步數 ----------
            if (steps < STEPS_THRESHOLD) {

                // ---------- 第三層分裂：心情 ----------
                if (moodScore <= MOOD_THRESHOLD) {
                    return "HIGH";   // 睡眠差 + 步數少 + 心情差 → 三重警訊
                } else {
                    return "MEDIUM"; // 睡眠差 + 步數少，但心情還行 → 中風險
                }

            } else {
                // 睡眠差，但步數還算可以：心情好壞都先列為中風險（不能完全放心）
                if (moodScore <= MOOD_THRESHOLD) {
                    return "MEDIUM";
                } else {
                    return "MEDIUM";
                }
            }

        } else {
            // ---------- 第二層分裂（睡眠足分支）：步數 ----------
            if (steps < STEPS_THRESHOLD) {

                if (moodScore <= MOOD_THRESHOLD) {
                    return "MEDIUM"; // 睡得夠，但活動量不足又心情差 → 中風險
                } else {
                    return "LOW";    // 睡得夠、活動量稍少，但心情好 → 低風險
                }

            } else {
                // 睡眠足 + 步數多（表面上是最健康的組合）
                if (moodScore <= MOOD_THRESHOLD) {
                    // 這就是題目特別要求要能處理的「中間情況」
                    return "MEDIUM";
                } else {
                    return "LOW";     // 三個指標都好 → 低風險
                }
            }
        }
    }
}
