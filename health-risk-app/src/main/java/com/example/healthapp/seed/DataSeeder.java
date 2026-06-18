package com.example.healthapp.seed;

import com.example.healthapp.model.HealthLog;
import com.example.healthapp.repository.HealthLogRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 這個類別實作 CommandLineRunner，代表「Spring Boot 啟動完成後，自動執行一次」。
 * 它的功能對應到題目文件 2.3 節建議的種子資料 Prompt：
 *
 *   「幫我生成一位使用者過去 90 天的健康日誌資料...
 *    刻意安排資料分布在三種組合：①睡眠少步數少心情差(約25天)
 *    ②數值混合普通(約40天) ③睡眠足步數多心情好(約25天)」
 *
 * 我們不是呼叫外部 AI 來生成 SQL，而是直接用 Java 程式碼依照同樣的規律隨機產生，
 * 效果等價，而且每次啟動都是「全新但符合規律」的資料，方便你示範整個流程。
 *
 * 重點：risk_level 欄位在種子資料階段「故意留空（null）」，
 * 完全符合題目文件 2.2 節的備註：「風險等級（由決策樹邏輯計算後寫入，非種子資料）」。
 * 真正的風險等級會在 Controller 回傳資料給前端的當下，才用決策樹現場算出來。
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final HealthLogRepository repository;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    public DataSeeder(HealthLogRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        // 如果資料庫裡已經有資料（例如你重啟過伺服器），就不要再灌一次，避免資料越生越多
        if (repository.count() > 0) {
            System.out.println("[DataSeeder] 偵測到資料庫已有資料，略過種子資料產生。");
            return;
        }

        Random random = new Random(42); // 固定種子，方便每次示範結果一致、可重現
        int totalDays = 90;

        // 依題目建議比例：25 天差 / 40 天普通 / 25 天好，先放進 list 再洗牌打散順序，
        // 避免「最差的 25 天全部連續出現」這種不自然的排列。
        List<String> categories = new ArrayList<>();
        for (int i = 0; i < 25; i++) categories.add("POOR");
        for (int i = 0; i < 40; i++) categories.add("MIXED");
        for (int i = 0; i < 25; i++) categories.add("GOOD");
        Collections.shuffle(categories, random);

        LocalDate startDate = LocalDate.now().minusDays(totalDays - 1);
        List<HealthLog> generated = new ArrayList<>();

        for (int i = 0; i < totalDays; i++) {
            LocalDate date = startDate.plusDays(i);
            String category = categories.get(i);

            double sleepHours;
            int steps;
            int moodScore;

            switch (category) {
                case "POOR" -> {
                    sleepHours = round1(4.0 + random.nextDouble() * 1.5);   // 4.0 ~ 5.5
                    steps = 1000 + random.nextInt(2501);                    // 1000 ~ 3500
                    moodScore = 1 + random.nextInt(4);                      // 1 ~ 4
                }
                case "GOOD" -> {
                    sleepHours = round1(7.0 + random.nextDouble() * 2.0);   // 7.0 ~ 9.0
                    steps = 6000 + random.nextInt(4001);                    // 6000 ~ 10000
                    moodScore = 6 + random.nextInt(4);                      // 6 ~ 9
                }
                default -> { // MIXED
                    sleepHours = round1(5.5 + random.nextDouble() * 2.0);   // 5.5 ~ 7.5
                    steps = 3500 + random.nextInt(2501);                    // 3500 ~ 6000
                    moodScore = 4 + random.nextInt(4);                      // 4 ~ 7
                }
            }

            HealthLog log = new HealthLog();
            log.setLogDate(date.format(DATE_FORMAT));
            log.setSleepHours(sleepHours);
            log.setSteps(steps);
            log.setMoodScore(moodScore);
            log.setRiskLevel(null); // 種子資料故意不填風險等級
            generated.add(log);
        }

        // 額外手動插入 3 筆「睡眠足、步數多，但心情很差」的特殊案例，
        // 這是題目評分表特別點名要檢查的中間情況，方便你跟助教展示
        // 決策樹真的有把「心情」納入判斷，不會被睡眠和步數蓋過去。
        int[] specialIndexes = {10, 40, 70};
        for (int idx : specialIndexes) {
            HealthLog edgeCase = new HealthLog();
            edgeCase.setLogDate(startDate.plusDays(idx).format(DATE_FORMAT));
            edgeCase.setSleepHours(8.0);
            edgeCase.setSteps(7500);
            edgeCase.setMoodScore(2); // 心情很差
            edgeCase.setRiskLevel(null);
            generated.set(idx, edgeCase); // 取代掉原本那天的資料
        }

        for (HealthLog log : generated) {
            repository.insert(log);
        }

        System.out.println("[DataSeeder] 已產生 " + generated.size() + " 天的健康日誌種子資料。");
    }

    private double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
