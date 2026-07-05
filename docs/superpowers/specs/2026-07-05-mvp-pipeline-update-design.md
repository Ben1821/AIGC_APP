# FinMaze MVP Pipeline Update — 設計文件

> 對接文件:`SPEC.md`(v0.3 / v3 技術規格書)、`level.md`(關卡內容草稿)
> 本文件記錄 SPEC.md v3 與 level.md 之間的內容衝突，以及雙方確認後的最終決策，作為後續 `writing-plans` 實作計畫的依據。

## 背景

`SPEC.md` v3 定義了完整的技術架構(首頁→關卡列表→地圖→AR導航→任務→作答→AI分析的迴圈，含 CameraX/Media3/osmdroid/BlueLM 整合)。但目前 repo 內的程式碼是舊版 v0.2 架構(`ScenarioScreen`/`KnowledgeCardScreen`/`ReportScreen`/`BackpackScreen`)，且 `res/drawable`、`res/raw` 已就位的美術素材(`part1~3_qua.png`、`part1~3_title.png`、`part1~3_video.mp4`)實際對應的是另一份內容草稿 `level.md`，而非 `SPEC.md §6` 寫的「好想買新手機」單一主題三題。

本次更新的目標：**保留 SPEC.md 的技術架構決策，但用 level.md 的內容(打工→投資→手機分期三階段人生故事)取代 SPEC §6/§7.4 的題目與人格分析設計**，並清除舊版 v0.2 的畫面與資料模型。

### 命名優先順序(解決衝突)

`SPEC.md`(v0.3)文字本身在 §4.1/§7.1/§10 已經採用 `partId`／`MissionPart`／`PartStatus`／`FinMazeAiService`／`MissionPartRepository`／`QuestionContent` 這套命名；**目前 repo 裡的實際程式碼是尚未依 SPEC.md v0.3 更新的舊版 v0.2 殘留**(`nodeId`／`MissionNode`／`NodeStatus`／`RiskExplanationService`／獨立的 `ScenarioScreen`+`KnowledgeCardScreen` 兩頁式作答/觀念教學)。

本文件與 `SPEC.md`(v0.3)的命名一致，**兩者共同覆蓋現有程式碼的舊命名**；實作時一律採用 `partId`／`MissionPart`／`PartStatus`／`FinMazeAiService`／`MissionPartRepository`／`QuestionContent`，作答與觀念教學合併為單一 `QuestionScreen`(對應單一 `question/{partId}` route)，不還原成獨立的 teaching 頁。若後續發現本文件與 `SPEC.md` 仍有命名衝突之處，**以本文件(level.md 整合版)為準**。

## 已確認的內容決策

### 關卡與題目內容(取代 SPEC §6)

第一關標題：**「大學生活系列之一：初入社會」**(取代原「好想買新手機」)。

| partId | 主題 | GPS 位置標籤 | 座標(沿用 SPEC §4.2 舊值)     |
|---|---|---|-------------------------|
| part1 | 打工保證金詐騙(急徵校園行政助理，先付1,500元保證金) | 逢甲大學大門口 | 24.1788411, 120.6466322 |
| part2 | LINE投資群詐騙(室友邀入群組，「老師」要求先轉5,000元VIP) | 逢甲大學商學院 | 24.1783581, 120.6494951 |
| part3 | vivo X300 Ultra 手機分期(學生方案每月1,999元，限時話術) | 逢甲大學人言大樓正門口 | 24.1797159, 120.6485496 |

- 劇情本身**已內嵌於** `part*_qua.png` 圖片(漫畫式呈現)，程式不需要再重複顯示劇情文字，作答頁只需顯示圖片＋選項按鈕。
- 每題選項改為 **A/B/C**(取代 `opt_xxx` 命名)，語意：A=衝動/立即行動、B=詢問更多細節但未獨立查證、C=暫停並主動查證。
- 選項文字取自 `level.md`，改寫為簡體大陸慣用語風格(維持 SPEC C12 決策；圖片素材本身雖為繁體/台灣用語但視為既定美術資產，不追溯修改)。
- **移除 `RiskLevel`(HIGH/MEDIUM/SAFE)固定映射與風險徽章**；`ConceptLesson` 畫面只顯示「觀念教學說明＋學習建議」文字三態(Loading/成功/錯誤)＋免責聲明，不顯示風險等級標籤。
- 每個選項仍需要一份**兜底文案**(AI 失敗時使用)，比照 SPEC D3／§6 既有格式(explanation + advice)，內容依 A/B/C 語意個別撰寫，於實作階段補齊 9 份(3 partId × 3 選項)。

### Mission 開場台詞(新增，非 SPEC 原有功能)

`MissionScreen` 進入 `partN_title.png` 畫面前，先顯示一句**寫死**的固定引導文案(不呼叫 AI)：

- part1：「第一次找工作時，薪水固然重要，但更重要的是保護自己的個人資訊。」
- part2：「每一次投資決策，都反映了你面對風險的方式。」
- part3：「真正的理性消費，不只是買得起，而是買得安心。」

### AI 人格分析(取代 SPEC §7.4 的自由生成)

- `PersonalityReport` 資料結構**不變**(`personality: String`, `knowledgeAdvice: String`)。
- `analyze()` 的 prompt 直接把 level.md 提出的 6 型人格參考表(Guardian守護者／Analyst分析家／Planner規劃者／Opportunity Seeker機會探索者／Impulsive衝動決策者／Social Follower從眾依賴者，含各自行為特徵)以 Markdown 表格形式塞進 system/user prompt，連同使用者畫像與 3 個選擇(A/B/C)一起送給 BlueLM，**由 AI 自行判斷最符合哪一型**，不在 Kotlin 端寫分類演算法。
- 回應格式沿用 SPEC §7.4／§7.5：「金融人格特质:」「金融知识建议:」兩個標記拆解；AI 應在「金融人格特质:」段落自然帶出判定的型名與描述。
- AI 失敗時的兜底文案維持**一份通用綜合文案**(不特別分型)，比照 SPEC 既有設計。

## 畫面與導航改動

新增畫面(對應 SPEC §3.2 路由)：

- `LevelListScreen`(`levels`)：條列關卡卡片，首關可點、其餘鎖定占位。
- `ARNavScreen`(`arnav/{partId}`)：CameraX 後鏡頭預覽＋`arrow.png`依方位旋轉＋距離觸發(≤5m，可調，去抖動)＋debug「模擬抵達」。
- `MissionScreen`(`mission/{partId}`)：開場台詞→`partN_title.png`(距 start_btn 上方48dp置中)＋`start_btn.png`呼吸動畫→按下後 ExoPlayer 播放 `partN_video`→播畢暫停→置中圓角12dp題卡(顯示 `partN_qua.png` 情境圖)＋「作答」按鈕。
- `QuestionScreen`(`question/{partId}`)：取代並合併現有 `ScenarioScreen` + `KnowledgeCardScreen`，系統預設背景(無相機)，顯示 A/B/C 選項→送出後三態呈現觀念教學＋免責聲明；底部按鈕依進度顯示「前往下一個地點」或「前往 AI 分析」。
- `AnalysisScreen`(`analysis`)：取代 `ReportScreen`，三態呈現「金融人格特質」＋「金融知識建議」＋免責聲明，底部「回到關卡列表」。

導航路由整體改為 SPEC §3.2：`home → levels → map → arnav/{partId} → mission/{partId} → question/{partId} → map(×3) → analysis → levels`。

### 待刪除的舊版 v0.2 檔案

直接刪除(不保留)：

- `ui/backpack/BackpackScreen.kt`
- `ui/report/ReportScreen.kt`
- `ui/card/KnowledgeCardScreen.kt`、`ui/card/KnowledgeCardViewModel.kt`
- `ui/scenario/ScenarioScreen.kt`
- `domain/model/MissionNode.kt`、`domain/MissionNodeRepository.kt`、`domain/model/NodeStatus.kt`
- `domain/ScenarioContent.kt`
- `domain/model/RiskLevel.kt`、`domain/model/RiskExplanation.kt`
- `domain/RiskExplanationService.kt`、`domain/RiskExplanationPromptBuilder.kt`、`domain/RiskExplanationResponseParser.kt`、`data/BlueLmRiskExplanationService.kt`

上述功能改以新架構(`FinMazeAiService`含 `explain()`/`analyze()`、`MissionPartRepository`、`QuestionContent`、`PartStatus`)重寫，命名對齊 SPEC §4.1/§10。

`UserProfile` 由 `AgeGroup`/`FinanceLevel` 改為 `age: Int`(滑桿)、`occupation: String`、`education: EducationLevel`，首頁 UI 對應改為滑桿＋下拉/單選。

## 技術模組(沿用 SPEC §2/§4.5/§4.6，非本次新設計，僅確認落地範圍)

- Gradle 新增依賴：CameraX(`camera-core`/`camera-camera2`/`camera-lifecycle`/`camera-view`)、Media3(`media3-exoplayer`/`media3-ui`)。
- `AndroidManifest.xml` 補 `CAMERA` 權限與 `uses-feature camera.any required=false`。
- `data/sensor/OrientationProvider.kt`(`TYPE_ROTATION_VECTOR`)＋`ui/arnav/BearingCalculator.kt`：計算方位差以旋轉 `arrow.png`。
- `ui/arnav/ARNavViewModel.kt`：固定間隔讀取 `PlayerLocationProvider` 位置，計算與目標距離；≤`ARRIVAL_RADIUS_METERS`(預設5，可調)且連續多次讀數皆在範圍內(去抖動)才觸發抵達；debug build 顯示「模擬抵達」按鈕直接觸發。
- 相機僅用於 AR 導航頁與任務頁(進入作答即釋放)，定位僅前景使用、不持久化，比照 SPEC §8 合規紅線。

## 視覺／色彩系統(依 `color.md`)

`ui/theme/Color.kt`／`ExtendedColors.kt`／`Theme.kt` 改用 `color.md` 指定的低飽和配色，取代目前偏薄荷綠的預設值：

| Token | 色值 | 用途 |
|---|---|---|
| Primary / OnPrimary | `#3B695E` / `#FFFFFF` | 主要按鈕、重要高亮 |
| Secondary(Container) | `#D1E8E2` | 標籤、選中分頁膠囊底色 |
| Surface | `#FDFBF7` | 卡片、對話框背景 |
| Background | `#F5F3EE` | App 最底層畫布 |
| Error | `#BA1A1A` | 錯誤/刪除/警示 |
| Warning | `#E6A23C` | 警告/注意(網路不穩等) |
| Success | `#2E7D32` | 成功/完成/已確認 |
| Info | `#1976D2` | 一般通知/導引 |

`FinMazeExtendedColors` 需同步調整：移除 `riskHighBg/Fg`／`riskMediumBg/Fg`／`riskSafeBg/Fg`(風險徽章已移除，§已確認的內容決策)；`nodeLockedBg/Fg`／`nodeUnlockedBg/Fg`／`nodeCompletedBg/Fg` 依 `PartStatus`(LOCKED/TARGET/COMPLETED)重新命名為 `partLockedBg/Fg`／`partTargetBg/Fg`／`partCompletedBg/Fg`；`successBg/Fg`／`warningBg/Fg`／`infoBg/Fg` 依上表新色值更新。Dark theme 色值需另行調整对比度(color.md 僅提供 Light 值，Dark 版本沿用現有明暗轉換邏輯手動調整)。

## 錯誤處理

沿用 SPEC §7.6 既有的 `BlueLmException` 分類與重試策略(網路失敗/1001參數異常/1007內容審核/30001權限或限流/2003用量上限)，`explain()`／`analyze()` 共用同一套錯誤映射，僅 prompt 內容與兜底文案依本文件更新的內容重寫。

## 驗收標準

比照 SPEC §12 Definition of Done，額外加上：

- [ ] LevelList 首關標題顯示「大學生活系列之一：初入社會」。
- [ ] part1/2/3 地圖圖示位置對應「逢甲大學大門口／商學院／人言大樓正門口」。
- [ ] MissionScreen 在 title 畫面前顯示對應的固定開場台詞。
- [ ] 作答頁選項為 A/B/C，不顯示風險等級徽章。
- [ ] AnalysisScreen 顯示的人格分析文字由 BlueLM 依 6 型參考表判斷生成，AI 失敗時顯示通用兜底綜合文案。
- [ ] 舊版 v0.2 檔案(BackpackScreen/ReportScreen/KnowledgeCardScreen/ScenarioScreen/MissionNode 相關)已刪除，無殘留引用；全專案命名統一為 partId/MissionPart/PartStatus/FinMazeAiService/MissionPartRepository/QuestionContent。
- [ ] 主題色改用 `color.md` 指定色值，`ExtendedColors` 移除風險徽章色、`node*` 改名為 `part*`。
