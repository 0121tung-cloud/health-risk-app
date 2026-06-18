package com.example.healthapp.service;

import com.example.healthapp.model.HealthLog;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 「進階做法（加分）」：用資訊增益（Information Gain）驗證決策樹的門檻值。
 *
 * 老師在題目文件裡提到：C4.5 演算法實際運作時，不是憑經驗設門檻，
 * 而是把每一個候選門檻值都試過一次，計算「切下去之後，亂度降低了多少」，
 * 亂度降低最多的那個門檻，就是最值得拿來分裂的門檻。
 *
 * 這裡的「亂度」用 Shannon Entropy（熵）衡量：
 *   entropy(S) = - Σ p_i * log2(p_i)
 * 其中 p_i 是「風險等級 = i」這個類別在資料集中佔的比例。
 * entropy 越高代表這群資料的風險等級越混亂、越難預測；entropy = 0 代表這群資料
 * 全部都是同一種風險等級，非常「純」。
 *
 * Information Gain（資訊增益）= 切分前的 entropy - 切分後兩邊的「加權平均 entropy」
 * 數字越大，代表這個門檻把資料切得越乾淨、越有鑑別力。
 */
@Service
public class InformationGainService {

    /** 計算一群標籤（例如 ["HIGH","HIGH","LOW",...]）的 entropy */
    private double entropy(List<String> labels) {
        if (labels.isEmpty()) {
            return 0.0;
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String label : labels) {
            counts.merge(label, 1, Integer::sum);
        }
        double total = labels.size();
        double result = 0.0;
        for (int count : counts.values()) {
            double p = count / total;
            result -= p * (Math.log(p) / Math.log(2));
        }
        return result;
    }

    /** 把一個 double 四捨五入到小數點後 4 位，方便閱讀 */
    private double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    /**
     * 針對「睡眠時數」這個特徵，掃過幾個候選門檻值，找出資訊增益最高的那個。
     * splitRule: 小於門檻值 => 左邊；大於等於 => 右邊
     */
    private Map<String, Object> bestSleepThreshold(List<HealthLog> logs, double baseEntropy) {
        double[] candidates = {5.0, 5.5, 6.0, 6.5, 7.0};
        Map<String, Object> best = null;
        double bestGain = -1;

        for (double threshold : candidates) {
            List<String> left = logs.stream()
                    .filter(l -> l.getSleepHours() < threshold)
                    .map(HealthLog::getRiskLevel).toList();
            List<String> right = logs.stream()
                    .filter(l -> l.getSleepHours() >= threshold)
                    .map(HealthLog::getRiskLevel).toList();

            double gain = computeGain(baseEntropy, left, right, logs.size());

            if (gain > bestGain) {
                bestGain = gain;
                best = new LinkedHashMap<>();
                best.put("feature", "sleepHours");
                best.put("threshold", threshold);
                best.put("informationGain", round4(gain));
            }
        }
        return best;
    }

    private Map<String, Object> bestStepsThreshold(List<HealthLog> logs, double baseEntropy) {
        int[] candidates = {3000, 3500, 4000, 4500, 5000, 5500};
        Map<String, Object> best = null;
        double bestGain = -1;

        for (int threshold : candidates) {
            List<String> left = logs.stream()
                    .filter(l -> l.getSteps() < threshold)
                    .map(HealthLog::getRiskLevel).toList();
            List<String> right = logs.stream()
                    .filter(l -> l.getSteps() >= threshold)
                    .map(HealthLog::getRiskLevel).toList();

            double gain = computeGain(baseEntropy, left, right, logs.size());

            if (gain > bestGain) {
                bestGain = gain;
                best = new LinkedHashMap<>();
                best.put("feature", "steps");
                best.put("threshold", threshold);
                best.put("informationGain", round4(gain));
            }
        }
        return best;
    }

    private Map<String, Object> bestMoodThreshold(List<HealthLog> logs, double baseEntropy) {
        int[] candidates = {3, 4, 5, 6};
        Map<String, Object> best = null;
        double bestGain = -1;

        for (int threshold : candidates) {
            // 心情用 <= threshold 當作左邊（心情差），> threshold 當右邊（心情好）
            List<String> left = logs.stream()
                    .filter(l -> l.getMoodScore() <= threshold)
                    .map(HealthLog::getRiskLevel).toList();
            List<String> right = logs.stream()
                    .filter(l -> l.getMoodScore() > threshold)
                    .map(HealthLog::getRiskLevel).toList();

            double gain = computeGain(baseEntropy, left, right, logs.size());

            if (gain > bestGain) {
                bestGain = gain;
                best = new LinkedHashMap<>();
                best.put("feature", "moodScore");
                best.put("threshold", threshold);
                best.put("informationGain", round4(gain));
            }
        }
        return best;
    }

    private double computeGain(double baseEntropy, List<String> left, List<String> right, int total) {
        double leftWeight = (double) left.size() / total;
        double rightWeight = (double) right.size() / total;
        double weightedChildEntropy = leftWeight * entropy(left) + rightWeight * entropy(right);
        return baseEntropy - weightedChildEntropy;
    }

    /**
     * 總入口：給定目前資料庫裡所有「已經算好風險等級」的紀錄，
     * 回傳整體 entropy，以及三個特徵各自「目前使用的門檻」與「掃描候選後找到的最佳門檻」。
     */
    public Map<String, Object> analyze(List<HealthLog> logs) {
        List<String> allLabels = logs.stream().map(HealthLog::getRiskLevel).toList();
        double baseEntropy = entropy(allLabels);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sampleSize", logs.size());
        result.put("baseEntropy", round4(baseEntropy));
        result.put("currentThresholds", Map.of(
                "sleepHours", DecisionTreeService.SLEEP_THRESHOLD_HOURS,
                "steps", DecisionTreeService.STEPS_THRESHOLD,
                "moodScore", DecisionTreeService.MOOD_THRESHOLD
        ));
        result.put("bestSleepHoursSplit", bestSleepThreshold(logs, baseEntropy));
        result.put("bestStepsSplit", bestStepsThreshold(logs, baseEntropy));
        result.put("bestMoodScoreSplit", bestMoodThreshold(logs, baseEntropy));
        return result;
    }
}
