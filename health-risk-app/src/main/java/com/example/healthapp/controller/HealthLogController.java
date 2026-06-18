package com.example.healthapp.controller;

import com.example.healthapp.model.HealthLog;
import com.example.healthapp.repository.HealthLogRepository;
import com.example.healthapp.service.DecisionTreeService;
import com.example.healthapp.service.InformationGainService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * 整個系統的「大門」：前端網頁所有的 fetch() 呼叫，最後都會打到這裡的某一個方法。
 *
 * 資料流向（這張說明也建議直接寫進 README）：
 *
 *   瀏覽器 (index.html + app.js)
 *        │  fetch('/health-logs', {method:'POST', body: JSON...})
 *        ▼
 *   HealthLogController            ← 你現在在看的這個檔案
 *        │  呼叫 decisionTreeService.classifyRisk(...) 算出風險
 *        │  呼叫 repository.insert(...) 寫入資料庫
 *        ▼
 *   HealthLogRepository  →  SQLite (health.db)
 *
 * 回應則是反過來：DB → Repository → Controller（包成 JSON）→ 瀏覽器畫面更新。
 */
@RestController
@RequestMapping("/health-logs")
@CrossOrigin(origins = "*") // 方便前後端分開部署時也能互相呼叫，正式上線可依需求收緊
public class HealthLogController {

    private final HealthLogRepository repository;
    private final DecisionTreeService decisionTreeService;
    private final InformationGainService informationGainService;

    public HealthLogController(HealthLogRepository repository,
                                DecisionTreeService decisionTreeService,
                                InformationGainService informationGainService) {
        this.repository = repository;
        this.decisionTreeService = decisionTreeService;
        this.informationGainService = informationGainService;
    }

    /**
     * 幫一筆 HealthLog 補上（或覆蓋）由決策樹「現場計算」出來的風險等級。
     * 即使是很久以前、種子資料時還沒有風險等級的紀錄，這裡也會即時算給它，
     * 確保前端歷史列表上的每一筆都看得到風險徽章。
     */
    private HealthLog withComputedRisk(HealthLog log) {
        String risk = decisionTreeService.classifyRisk(log.getSleepHours(), log.getSteps(), log.getMoodScore());
        log.setRiskLevel(risk);
        return log;
    }

    // GET /health-logs  ── 取得所有健康日誌紀錄
    @GetMapping
    public List<HealthLog> getAll() {
        List<HealthLog> logs = repository.findAll();
        logs.forEach(this::withComputedRisk);
        return logs;
    }

    // GET /health-logs/risk ── 依決策樹邏輯計算並回傳「目前」（最新一筆）的風險等級
    @GetMapping("/risk")
    public ResponseEntity<HealthLog> getCurrentRisk() {
        return repository.findLatest()
                .map(this::withComputedRisk)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    // GET /health-logs/info-gain ── 進階加分功能：資訊增益分析
    @GetMapping("/info-gain")
    public ResponseEntity<Map<String, Object>> getInformationGain() {
        List<HealthLog> logs = repository.findAll();
        if (logs.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        logs.forEach(this::withComputedRisk);
        return ResponseEntity.ok(informationGainService.analyze(logs));
    }

    // POST /health-logs ── 新增一筆健康日誌（送出時就用決策樹算好風險並存入 DB）
    @PostMapping
    public ResponseEntity<HealthLog> create(@RequestBody HealthLog input) {
        withComputedRisk(input);
        long id = repository.insert(input);
        input.setId(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(input);
    }

    // PUT /health-logs/{id} ── 修改指定日誌，並重新計算風險
    @PutMapping("/{id}")
    public ResponseEntity<HealthLog> update(@PathVariable long id, @RequestBody HealthLog input) {
        return repository.findById(id)
                .map(existing -> {
                    input.setId(id);
                    withComputedRisk(input);
                    repository.update(input);
                    return ResponseEntity.ok(input);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE /health-logs/{id} ── 刪除指定日誌
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        int affected = repository.deleteById(id);
        if (affected == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    // 簡單的例外處理，避免前端收到很醜的 500 錯誤頁面
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> handleNotFound() {
        return ResponseEntity.notFound().build();
    }
}
