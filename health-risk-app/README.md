# 智慧健康日誌與風險評估系統

期末挑戰個人實戰 · 題目 A · 計算機概論

一個讓使用者記錄每天「睡眠時數 / 步數 / 心情分數」，並用**決策樹**自動判斷
目前健康風險等級（低 / 中 / 高）的全端小型系統。

## 1. 系統架構一覽

```
┌────────────────────┐        HTTP (fetch)        ┌─────────────────────────┐
│   前端網頁           │  ───────────────────────▶  │   Java 後端 (Spring Boot) │
│ index.html/app.js   │  ◀───────────────────────  │   HealthLogController     │
└────────────────────┘        JSON                 └────────────┬─────────────┘
                                                                  │ 呼叫
                                                     ┌────────────▼─────────────┐
                                                     │ DecisionTreeService       │
                                                     │（睡眠→步數→心情 三層判斷）  │
                                                     └────────────┬─────────────┘
                                                                  │ 委派存取
                                                     ┌────────────▼─────────────┐
                                                     │ HealthLogRepository       │
                                                     │（JdbcTemplate 純 SQL）     │
                                                     └────────────┬─────────────┘
                                                                  │
                                                     ┌────────────▼─────────────┐
                                                     │ SQLite (health.db)        │
                                                     │ 資料表：health_logs        │
                                                     └────────────────────────────┘
```

或用 Mermaid 表示資料流（GitHub 會自動畫出來）：

```mermaid
flowchart LR
    A[使用者瀏覽器<br/>index.html / app.js] -- "fetch('/health-logs')" --> B[HealthLogController]
    B --> C[DecisionTreeService<br/>決策樹分類]
    B --> D[HealthLogRepository]
    D --> E[(SQLite health.db)]
    C -.->|附上 riskLevel| B
    B -- JSON 回應 --> A
```

## 2. 各模組職責

| 模組 | 檔案 | 負責的事 |
|---|---|---|
| 前端網頁 | `static/index.html`, `static/app.js`, `static/style.css` | 畫面顯示、表單輸入、呼叫 API、把回應畫成圖表/表格/儀表 |
| REST API | `controller/HealthLogController.java` | 接收前端請求，組合 Repository 與決策樹的結果，回傳 JSON |
| 決策樹（DM/ML） | `service/DecisionTreeService.java` | 純邏輯：輸入三個健康特徵，輸出風險等級字串 |
| 資訊增益分析（進階） | `service/InformationGainService.java` | 計算 entropy 與資訊增益，驗證/尋找最佳決策樹門檻值 |
| 資料庫存取 | `repository/HealthLogRepository.java` | 唯一會寫 SQL 的地方，負責 CRUD |
| 種子資料 | `seed/DataSeeder.java` | 啟動時自動產生 90 天模擬資料，分布規律對應題目要求 |
| 資料表結構 | `resources/schema.sql` | 定義 `health_logs` 資料表 |

## 3. 資料表設計

```sql
CREATE TABLE health_logs (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    log_date     TEXT    NOT NULL,   -- yyyy-MM-dd
    sleep_hours  REAL    NOT NULL,
    steps        INTEGER NOT NULL,
    mood_score   INTEGER NOT NULL,   -- 1~10
    risk_level   TEXT                -- LOW / MEDIUM / HIGH，由決策樹現場計算
);
```

## 4. 決策樹邏輯（核心 DM/ML 模組）

三層判斷，每層只看一個特徵，符合題目要求「先判斷一個特徵，再依結果判斷下一個特徵」：

```
睡眠時數 < 6 小時？
├─ 是 → 步數 < 4000？
│       ├─ 是 → 心情 ≤ 4？ → 高風險 ；否則 → 中風險
│       └─ 否 → 中風險（不分心情，因為睡眠不足仍是隱憂）
└─ 否 → 步數 < 4000？
        ├─ 是 → 心情 ≤ 4？ → 中風險 ；否則 → 低風險
        └─ 否 → 心情 ≤ 4？ → 中風險（睡眠、步數都好，但心情差，仍標記中風險）
                否則 → 低風險
```

門檻值：睡眠 6 小時 / 步數 4000 步 / 心情 4 分，皆可在
`DecisionTreeService` 頂端的常數一次調整。

**中間情況測試**：種子資料中刻意安插了 3 筆「睡眠 8 小時、步數 7500、心情 2 分」
的紀錄（`DataSeeder.specialIndexes`），用來驗證系統不會因為睡眠和步數正常，
就忽略心情低落這個警訊 —— 這幾筆紀錄應該被分類為「中風險」而非「低風險」。

## 5. API 一覽

| 方法 | 路徑 | 說明 |
|---|---|---|
| GET | `/health-logs` | 取得全部健康日誌（已附上即時計算的 `riskLevel`） |
| POST | `/health-logs` | 新增一筆紀錄，送出時即用決策樹算好風險並寫入 |
| PUT | `/health-logs/{id}` | 修改指定紀錄，重新計算風險 |
| DELETE | `/health-logs/{id}` | 刪除指定紀錄 |
| GET | `/health-logs/risk` | 回傳「最新一筆」紀錄的風險等級 |
| GET | `/health-logs/info-gain` | 進階加分：回傳整體 entropy，以及各特徵掃描候選門檻後的最佳資訊增益 |

## 6. 本機執行方式

**前置需求**：JDK 17 以上。

### 方法一：用 IntelliJ IDEA（推薦給第一次碰 Java 專案的人）

1. 開啟 IntelliJ IDEA → `Open` → 選擇這個資料夾（裡面有 `pom.xml`）。
2. IDEA 會自動偵測這是 Maven 專案，右下角會跳出視窗下載相依套件，稍等它跑完。
3. 打開 `HealthAppApplication.java`，按綠色三角形「執行」。
4. 看到 log 印出 `Tomcat started on port 8080` 就代表成功了。
5. 瀏覽器打開 `http://localhost:8080` 即可看到畫面。

### 方法二：用終端機 + Maven

```bash
mvn spring-boot:run
```

第一次執行會自動下載相依套件（需要網路），完成後同樣打開
`http://localhost:8080`。

## 7. 部署到雲端（繳交需要 Live Demo URL）

建議使用 **Railway** 或 **Render**（皆有免費方案，且都支援直接讀 `pom.xml`
或本專案附的 `Dockerfile`）：

1. 先把專案 push 到 GitHub（見第 8 節）。
2. 到 Railway／Render 用「New Project → Deploy from GitHub repo」匯入這個 repo。
3. 平台通常會自動偵測到 `Dockerfile` 並用它建置；如果平台問你 Build
   Command／Start Command，可填：
   - Build：`mvn clean package -DskipTests`
   - Start：`java -jar target/health-risk-app.jar`
4. 確認平台有設定 `PORT` 環境變數（Railway/Render 通常會自動注入），
   本專案的 `application.properties` 已經寫好 `server.port=${PORT:8080}` 來配合。
5. 部署完成後打開平台給的網址，確認可以看到頁面、新增一筆紀錄、風險徽章
   會正確變色，再把這個網址填進 Moodle 表單的 Live Demo URL。

⚠️ 注意：SQLite 是存在「檔案系統」裡的，多數雲端平台的檔案系統在每次
重新部署（redeploy）後會重置，種子資料會在伺服器重啟時重新產生一次
（`DataSeeder` 偵測到資料庫是空的就會自動補回 90 天資料），不用擔心打開
連結時是空的。

## 8. 上傳 GitHub

```bash
cd health-risk-app
git init
git add .
git commit -m "init: 智慧健康日誌與風險評估系統"
git branch -M main
git remote add origin <你的 GitHub repo URL>
git push -u origin main
```

記得把 Repository 設成 Public，並把網址填進繳交表單。

## 9. AI 協作紀錄

本專案的程式碼是與 AI（Claude）以對話方式逐步討論架構、決策樹設計與資訊增益
驗證方法後產生。完整對話紀錄已依規定匯出，作為 Prompt 工程能力的佐證附件一併繳交。
