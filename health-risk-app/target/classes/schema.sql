-- health_logs：每天一筆，記錄睡眠時數、步數、心情分數
-- IF NOT EXISTS：表示如果這張表已經存在（例如你重啟過好幾次伺服器），
-- 就不要重複建立，避免噴錯，也不會清空已有的資料。
CREATE TABLE IF NOT EXISTS health_logs (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    log_date     TEXT    NOT NULL,
    sleep_hours  REAL    NOT NULL,
    steps        INTEGER NOT NULL,
    mood_score   INTEGER NOT NULL,
    risk_level   TEXT
);
