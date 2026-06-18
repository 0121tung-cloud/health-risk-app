package com.example.healthapp.model;

/**
 * 這個類別代表「一筆健康日誌紀錄」，對應資料表 health_logs 的一個 row。
 * 它本身不包含任何邏輯，只是一個資料容器（業界常稱為 POJO / DTO）。
 *
 * riskLevel 這個欄位比較特別：它不一定是資料庫裡存的值，
 * 很多時候是 Controller 在回傳給前端之前，「臨時用決策樹算出來」貼上去的標籤。
 */
public class HealthLog {

    private Long id;
    private String logDate;     // 格式 yyyy-MM-dd，例如 "2026-06-18"
    private double sleepHours;  // 睡眠時數，例如 7.5
    private int steps;          // 當日步數
    private int moodScore;      // 心情分數 1~10
    private String riskLevel;   // "LOW" / "MEDIUM" / "HIGH"，可能為 null

    public HealthLog() {
    }

    public HealthLog(Long id, String logDate, double sleepHours, int steps, int moodScore, String riskLevel) {
        this.id = id;
        this.logDate = logDate;
        this.sleepHours = sleepHours;
        this.steps = steps;
        this.moodScore = moodScore;
        this.riskLevel = riskLevel;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLogDate() {
        return logDate;
    }

    public void setLogDate(String logDate) {
        this.logDate = logDate;
    }

    public double getSleepHours() {
        return sleepHours;
    }

    public void setSleepHours(double sleepHours) {
        this.sleepHours = sleepHours;
    }

    public int getSteps() {
        return steps;
    }

    public void setSteps(int steps) {
        this.steps = steps;
    }

    public int getMoodScore() {
        return moodScore;
    }

    public void setMoodScore(int moodScore) {
        this.moodScore = moodScore;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }
}
