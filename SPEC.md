# 財智迷宮 FinMaze — 技術規格書 v3 (SPEC v3)

> 版本:v0.3(MVP / 比賽用垂直切片 — AR 實境導航 + 影片情境 + 多題闖關)
> 前版:`SPEC.md`(v0.2,osmdroid 地圖 + 單決策節點 + 素養報告)
> 對接文件:`BlueLM_API_Reference.md`(位於**專案根目錄**,非 `docs/`)
> 本文件僅為技術規格,**不含實作程式碼**。實作將依本 SPEC 分步進行。

---

## 0. 相對於 v0.2 的變更摘要

| # | 項目 | v0.2 | v0.3(本文件) | 決策依據 |
|---|------|------|----------------|----------|
| C1 | 首頁輸入 | 年齡段(單選)+ 金融知識水平(單選) | **年齡(滑桿)+ 職業 + 最高學歷** | 使用者要求 |
| C2 | 關卡呈現 | 直接進地圖顯示 3 節點 | **新增「關卡列表」頁**:條列顯示關卡標題／難度(星)／題目數;首關可點,其餘鎖定 | 使用者要求 |
| C3 | 章節與題目關係 | 3 個平行節點 | **1 關卡 =「好想買新手機」章節,內含 3 題;每題 = 地圖上 1 個地點 = 1 個 part** | 使用者描述之流程對齊 |
| C4 | 地點進入方式 | 地圖點擊節點直接進劇情 | **地圖點擊地點 → AR 後置鏡頭導航(arrow.png 指向目標座標)→ 距離約 5m 觸發關卡** | 使用者要求 |
| C5 | 到站判定 | **僅視覺點擊**(距離門檻列為 Non-Goal) | **改為距離觸發(約 5 公尺)**,並提供開發者「模擬抵達」開關 | 使用者要求(此為與 v0.2 的重大反轉) |
| C6 | 關卡任務呈現 | 純文字情境卡 + 選項 | **後置鏡頭 + partN_title.png + start_btn.png(呼吸動畫)→ partN_video → 題卡 → 作答** | 使用者要求 |
| C7 | 每題反饋 | 呼叫 BlueLM 生成風險解說(知識卡) | **維持**:每題作答後送 BlueLM,回傳「觀念教學」 | 沿用 |
| C8 | 結尾頁 | 素養報告頁(條列 3 筆結果) | **改為 AI 分析頁**:送出全部作答 → 生成「金融人格特質分析 + 金融知識建議」 | 使用者要求 |
| C9 | 背包頁 / 隊伍列 | 有(裝飾性收集) | **移除**(不在本次 pipeline 內) | 對齊使用者描述之流程 |
| C10 | 地圖圖示 | 固定樣式 marker | **圖示需隨地圖縮放改變大小**;狀態分:目標／完成／鎖定 | 使用者要求 |
| C11 | 素材資產 | 無 | **新增**:arrow.png、part1~3_title.png、start_btn.png、part1~3_video、地圖狀態圖示 | 使用者要求 |
| C12 | 用詞風格 | 大陸慣用語 | **維持**大陸慣用語風格(情境/題目文字) | 沿用 v0.2 之 C7 |

延續 v0.2、**維持不變**的既有決策:

| # | 議題 | 本 SPEC 採用 |
|---|------|--------------|
| D1 | `minSdk` | **26** |
| D2 | 風險等級/標籤來源 | 選項固定映射;AI 僅生成解說、學習建議與人格分析文字,不決定風險等級 |
| D3 | AI 呼叫失敗處理 | 錯誤提示 + 重試 + 每選項預寫兜底文案,流程仍可走完 |
| D4 | model 名稱 | 固定 `Doubao-Seed-2.0-pro` |
| D5 | `request_id` / `requestId` | 預設 `request_id`;回 `1001` 改 `requestId` 重試(§7.6) |
| D6 | 地圖 SDK | osmdroid(免金鑰) |
| D7 | 金鑰管理 | `local.properties` → `BuildConfig.BLUELM_APP_KEY` |

---

## 1. 專案定位

**財智迷宮 FinMaze** 是一款金融反詐與消費素養教育 App。使用者從關卡列表選擇章節(MVP 僅開放第一關「好想買新手機」),進入地圖後以**後置鏡頭 AR 導航**走向真實地點,抵達後觸發情境影片與判斷題,系統以藍心大模型(BlueLM)即時生成觀念教學;完成該章節的 3 題後,再由 AI 綜合分析使用者的「金融人格特質」與「金融知識建議」。

**MVP 唯一要證明的事**:
> 「**關卡選擇 → 地圖 + AR 實境導航 → 抵達觸發 → 影片情境 + 判斷題 → AI 即時觀念教學 → AI 人格分析**」的完整迴圈,能在真機上跑通。

本 MVP 只實作**一個章節、3 個地點(即 3 題)、一條固定路線**,不做分支劇情,不追求內容廣度;地圖、AR、影片皆做到「能表現核心概念」即可。

---

## 2. 技術棧

| 層面 | 選型 | 說明 |
|------|------|------|
| 語言 | Kotlin | — |
| UI | Jetpack Compose | 單一 Activity + Compose Navigation |
| 架構 | MVVM | ViewModel + `StateFlow` 驅動 UI |
| 網路 | Retrofit + OkHttp | 對接 BlueLM `/v1/chat/completions` |
| JSON | kotlinx.serialization | 序列化請求 / 反序列化回應 |
| 非同步 | Kotlin Coroutines | ViewModel `viewModelScope` |
| 地圖 | osmdroid(`org.osmdroid:osmdroid-android`) | OpenStreetMap 底圖、玩家定位、地點圖示;**免 API Key**;圖示大小隨縮放調整(§4.4) |
| 定位 | `FusedLocationProviderClient` | 地圖顯示定位藍點 + **AR 導航期間持續讀取位置以計算與目標距離(觸發用)** |
| **相機 / AR** | **CameraX**(`androidx.camera:camera-*`) | 後置鏡頭預覽,作為 AR 導航與關卡任務的背景畫面 |
| **方位感測** | **SensorManager**(`TYPE_ROTATION_VECTOR`)+ `Location.bearingTo` | 計算裝置朝向與目標座標方位差,驅動 arrow.png 旋轉(§4.6) |
| **影片播放** | **AndroidX Media3 ExoPlayer**(`androidx.media3:media3-exoplayer` + `media3-ui`) | 播放 partN_video;播畢暫停並疊加題卡 |
| 資料儲存 | **無資料庫**;純記憶體狀態 | App 關閉即清空 |
| minSdk | **26**(見 D1) | CameraX、osmdroid、Media3 皆相容 |
| 金鑰管理 | `local.properties` → `BuildConfig` | 僅 `BLUELM_APP_KEY` 需要 |

**明確不使用**:資料庫(Room/SQLite/DataStore)、Google Maps SDK、ARCore/Sceneform(僅用「相機預覽 + 感測器旋轉箭頭」的輕量 AR,不做平面偵測與 3D 錨定)、語音辨識、任何雲端登入/後端。

### 2.1 權限(AndroidManifest.xml)

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.INTERNET" />

<uses-feature android:name="android.hardware.camera.any" android:required="false" />
```

- **CAMERA**:AR 導航頁與關卡任務頁(未進入作答前)顯示後置鏡頭預覽。進入作答畫面後即釋放相機(見 §5.6)。
- **定位**:地圖藍點 + AR 導航期間計算與目標距離(觸發判定)。仍為前景使用,**不做背景定位、不記錄軌跡、不上傳、不持久化**。
- 進入需要相機/定位的頁面時以標準執行時權限流程請求;拒絕時提供對應降級(見 §9)。

### 2.2 素材資產(res/drawable、res/raw)

| 檔名 | 位置(建議) | 用途 |
|------|--------------|------|
| `arrow.png` | `res/drawable/` | AR 導航箭頭,畫面中間偏下,頭部朝向目標(§4.6) |
| `part1_title.png` / `part2_title.png` / `part3_title.png` | `res/drawable/` | 各地點關卡任務的標題圖(§5.6) |
| `start_btn.png` | `res/drawable/` | 開始按鈕圖,含呼吸/跳動動畫(§5.6) |
| `part1_video` / `part2_video` / `part3_video` | `res/raw/`(建議 `.mp4`) | 各地點情境影片 |
| 地圖狀態圖示 | `res/drawable/` | `ic_node_target`(目標)、`ic_node_completed`(完成)、`ic_node_locked`(鎖定) |

> 素材由設計方提供;實作前若尚未提供,先以佔位圖(placeholder)接上流程,不阻斷開發。

---

## 3. MVP 範圍與使用者流程

### 3.1 使用者流程(單一章節,3 地點 = 3 題)

```
[首頁 Home]
  輸入:年齡(滑桿) + 職業 + 最高學歷
        │  點「開始」
        ▼
[關卡列表 LevelList]
  條列關卡:標題 / 難度(★) / 題目數
    ① 好想買新手機   ★     3題   🔓可進入
    ② (鎖定,資訊自由設計) 🔒
    ③ (鎖定,資訊自由設計) 🔒
        │  點擊「好想買新手機」
        ▼
[地圖頁 Map]
  osmdroid 底圖 + 玩家定位藍點 + 3 個地點圖示(圖示隨縮放縮放)
  地點狀態:🎯目標(可進入) / ✅已完成 / 🔒未解鎖
        │  點擊「目標」地點圖示
        ▼
[AR 導航頁 ARNav(targetPartId)]
  後置鏡頭預覽 + arrow.png(中間偏下,頭部持續朝向該地點座標)
        │  玩家實際距離目標 ≤ 約 5m(或開發者「模擬抵達」)
        ▼
[關卡任務頁 Mission(partId)] ── 後置鏡頭背景
  移除箭頭 → partN_title.png(按鈕上方 48dp、置中)+ start_btn.png(呼吸動畫)
        │  按 start_btn
        ▼
  播放 partN_video → 播畢暫停
        ▼
  置中圓角 12dp 題卡:顯示情境/題目文字 + 內含「作答」按鈕
        │  按「作答」→ 關閉後置鏡頭,背景切換為系統預設背景色
        ▼
[作答 Question(partId)] ── 系統預設背景
  顯示題目 + 可選答案選項
        │  使用者選擇 → 送 BlueLM
        ▼
  顯示該題「觀念教學」(Loading/成功/錯誤三態)
  畫面正下方按鈕:
    ・本地點完成、仍有下一地點 → 「前往下一個地點」
    ・第 3 個地點(part3)完成 → 「前往 AI 分析」
        │  按「前往下一個地點」
        ▼
  回 [地圖頁]:本地點圖示 → ✅完成;下一地點圖示 → 🎯目標
        │  (重複 3 次:part1 → part2 → part3;title 圖依序切換)
        ▼
  3 個地點皆完成後,按鈕文字為「前往 AI 分析」
        ▼
[AI 分析頁 Analysis]
  送出全部 3 題作答 → BlueLM 分析
  顯示:金融人格特質分析 + 金融知識建議
        │  畫面下方「回到關卡列表」
        ▼
  回 [關卡列表](本章節狀態重置或標記完成,見 §3.2)
```

### 3.2 導航路由(Compose Navigation)

| Route | 畫面 | 進入條件 |
|-------|------|----------|
| `home` | 首頁 | App 啟動起點 |
| `levels` | 關卡列表 | 首頁填妥後 |
| `map` | 地圖頁 | 關卡列表點擊「可進入」關卡;每次地點完成後返回 |
| `arnav/{partId}` | AR 導航頁 | 地圖點擊「目標」地點圖示 |
| `mission/{partId}` | 關卡任務頁(title+start+video+題卡) | AR 導航抵達觸發 |
| `question/{partId}` | 作答頁(題目+選項+觀念教學) | 任務頁按「作答」 |
| `analysis` | AI 分析頁 | 第 3 地點作答完成後,由作答頁「前往 AI 分析」進入 |

- `mission` 與 `question` 亦可實作為**同一 route 的兩個 UI 階段(state 驅動)**,以便共用 partId 與相機生命週期管理;上表以邏輯階段呈現。
- 「回到關卡列表」= 由 `analysis` `popBackStack` 回 `levels`;本 MVP 完成章節後將該章節標記為「已完成」(仍不解鎖第二關,第二關維持鎖定,資訊為自由設計之占位)。

---

## 4. 地圖與 AR 模組設計

### 4.1 資料模型

```kotlin
enum class PartStatus { LOCKED, TARGET, COMPLETED }   // 地圖地點狀態

data class LevelMeta(                 // 關卡列表用
    val levelId: String,
    val title: String,                // 例:「好想買新手機」
    val difficulty: Int,              // 星數(1~5)
    val questionCount: Int,           // 題目數
    val unlocked: Boolean             // 是否可點擊
)

data class MissionPart(               // 每個地點 = 一題
    val id: String,                   // part1 / part2 / part3
    val order: Int,                   // 1 起算
    val latitude: Double,
    val longitude: Double,
    val titleAsset: String,           // "part1_title" ...
    val videoAsset: String,           // "part1_video" ...
    val questionId: String            // 對應 §6 題目內容
)
```

### 4.2 地點座標(概略值,待現場覆核)

沿用逢甲大學校園作為實地場域(可依實際比賽場地覆寫);3 個地點對應「好想買新手機」的 3 題。

| 順序 | partId | 概略座標 | 對應題目主題(§6) |
|---|---|---|---|
| 1 | `part1` | `24.1804, 120.6459` | 3C 門市・現金卡/分期陷阱 |
| 2 | `part2` | `24.1793, 120.6465` | 網路超低價新機・預付詐騙 |
| 3 | `part3` | `24.1774, 120.6494` | 交友/群組・帶你買貨賺差價陷阱 |

> ⚠️ 座標為概略估算值,非實測 GPS;實作前建議於實際場地 drop pin / 走訪覆核後寫入 `MissionPartRepository`。因涉及 §4.5 的**距離觸發**,座標精確度直接影響體驗,務必實測。

### 4.3 關卡列表(§ point 2)

- 以垂直列表呈現關卡卡片,每張顯示:標題、難度(以 ★ 圖示數量呈現)、題目數。
- 第一關 `好想買新手機`(★、3 題)為 `unlocked = true`,可點擊 → 導向 `map`。
- 其餘關卡 `unlocked = false`,顯示鎖頭覆蓋,點擊無反應(或提示「敬請期待」)。其標題/難度/題目數為**自由設計之占位資料**,例:
  - ②「投資的第一桶金」★★ 4 題(鎖定)
  - ③「租屋不踩雷」★★★ 5 題(鎖定)

### 4.4 地圖圖示縮放(§ point 3 / C10)

- 地圖上 3 個地點以 osmdroid `Marker` 呈現,依 `PartStatus` 使用不同圖示(目標/完成/鎖定)。
- **圖示需隨地圖縮放層級改變大小**:監聽地圖 zoom 變化(osmdroid `MapListener`/縮放事件),依當前 `zoomLevel` 動態縮放 marker 圖示(例:以某基準 zoom 為 1.0 倍,依比例上下調整,並設定最小/最大像素上限避免過大或過小)。
- 玩家定位以藍點 marker 顯示,單次 `lastLocation` 讀取即可更新。

### 4.5 抵達觸發(§ point 5 / C5 — 與 v0.2 的重大反轉)

- **v0.2 曾將距離門檻列為 Non-Goal;v0.3 改為核心功能。**
- 在 AR 導航頁期間,持續(或以固定間隔,如每 1~2 秒)讀取玩家位置,計算與目標地點座標的距離(`Location.distanceTo`)。
- 當距離 **≤ 觸發半徑(預設 5 公尺,常數可調)** 時,自動導向 `mission/{partId}`。
- **實務風險與緩解**(必做):民用 GPS 水平誤差常達 3~10m,嚴格 5m 可能在真機難以穩定觸發。因此:
  - 觸發半徑設為常數 `ARRIVAL_RADIUS_METERS`,預設 5,可於程式或設定中調整(建議實測後校準,必要時放寬至 8~10m)。
  - 提供**開發者「模擬抵達」按鈕**(僅 debug build 或隱藏入口顯示),點擊即視為抵達,方便非現場測試與 Demo。
  - 觸發需連續數次讀數皆在半徑內(去抖動),避免 GPS 抖動誤觸。

### 4.6 AR 箭頭導航(§ point 4 / C4)

- 進入 `arnav/{partId}`:以 CameraX 顯示後置鏡頭全螢幕預覽作為背景。
- 於畫面**中間偏下方**疊加 `arrow.png`。
- **箭頭頭部持續朝向目標地點座標**:
  1. 以 `SensorManager` `TYPE_ROTATION_VECTOR` 取得裝置目前朝向方位角(azimuth,相對於地磁北)。
  2. 以玩家目前座標與目標座標計算目標方位角(`currentLocation.bearingTo(targetLocation)`)。
  3. 箭頭旋轉角度 = 目標方位角 − 裝置方位角(轉為 0~360,並做平滑處理避免抖動)。
  4. 依此角度旋轉 `arrow.png`,使頭部指向目標實際方向;玩家轉動手機時箭頭隨之更新。
- 導航頁同時執行 §4.5 的距離觸發判定;抵達即離開導航頁進入任務頁,箭頭移除。

---

## 5. 畫面規格

> 通用:Material3;主色/字體沿用專案預設 Theme。

### 5.1 首頁 HomeScreen(§ point 1 / C1)

- **年齡**:滑桿(Slider),範圍建議 12~80,單一整數值;即時顯示目前數值。
- **職業**:選單(下拉 `ExposedDropdownMenu` 或單選群組),列舉值例:`學生` / `上班族` / `自由業` / `退休` / `其他`(可調)。
- **最高學歷**:單選,列舉值:`國中(含以下)` / `高中職` / `專科/大學` / `碩士(含以上)`。
- 「開始」按鈕 → 寫入 `UserProfile` → 導向 `levels`。
- **合規紅線**:嚴禁任何身分證/銀行帳號/姓名/電話/Email 等個資輸入欄位(見 §8)。

### 5.2 關卡列表 LevelListScreen(新增)

- 垂直列表,每個關卡一張卡片:**標題 + 難度(★)+ 題目數**。
- 第一關 `好想買新手機`(★、3 題)可點擊 → `map`;其餘鎖定並顯示鎖頭。
- 頂部標題:「選擇關卡」。

### 5.3 地圖頁 MapScreen

- osmdroid `MapView`:初始鏡頭涵蓋 3 個地點;玩家定位藍點;3 個地點圖示(依 `PartStatus` 顯示目標/完成/鎖定;圖示隨縮放縮放,§4.4)。
- 點擊「🎯目標」地點 → 導向 `arnav/{partId}`;點擊「🔒鎖定」地點顯示提示不導航;點擊「✅完成」地點可選擇性提示「已完成」(不重進 AR)。
- 進入時請求定位權限;拒絕不阻斷瀏覽,僅不顯示藍點(但距離觸發將無法運作,需以開發者模擬抵達,見 §9)。

### 5.4 AR 導航頁 ARNavScreen(新增)

- 後置鏡頭全螢幕預覽(CameraX)。
- 中間偏下疊加 `arrow.png`,頭部持續指向目標座標(§4.6)。
- 可顯示輔助資訊(如剩餘距離,選配)。
- 抵達(§4.5)→ 自動進入 `mission/{partId}`。
- 頂部提供「返回地圖」入口;debug build 顯示「模擬抵達」。

### 5.5 關卡任務頁 MissionScreen(§ point 6 / C6)

以後置鏡頭為背景,分階段:

1. **標題階段**:移除箭頭;顯示 `partN_title.png`,其位置在 `start_btn.png` **上方間隔 48dp 且水平置中**;`start_btn.png` 具**呼吸/跳動動畫**(縮放循環,如 1.0↔1.08,配合透明度或位移的無限循環動畫)。
2. **影片階段**:按 `start_btn` → 以 Media3 ExoPlayer 播放 `partN_video`(疊在相機背景上或全螢幕)。播畢**暫停**。
3. **題卡階段**:播畢後顯示**置中、圓角 12dp 矩形**題卡;卡內顯示該題情境/題目文字,文字下方(仍在卡內)放「作答」按鈕。
4. 按「作答」→ **釋放/關閉後置鏡頭**,背景切換為**系統預設背景色**(Material3 `background`),導向作答階段。

### 5.6 作答頁 QuestionScreen(§ point 6 尾 / point 7 / C7)

- 背景為系統預設色(無相機)。
- 顯示題目文字 + 可選答案選項(對應 §6 該題選項,**不顯示**風險等級/標籤,避免劇透)。
- 使用者選擇一個選項 → 記錄 `decisions[partId] = optionId` → 呼叫 BlueLM(§7.3)。
- **觀念教學三態**:
  - Loading:載入指示。
  - 成功:顯示該題「觀念教學」(BlueLM 生成之解說 + 學習建議)+ 免責聲明(§8)。
  - 錯誤:錯誤文案 + 重試 + 「查看基本說明」(套用該題兜底文案,§6)。
- 畫面**正下方**按鈕(文字依情境):
  - 尚有下一地點 → 「**前往下一個地點**」→ `popBackStack` 回 `map`,本地點 `COMPLETED`、下一地點 `TARGET`。
  - 這是第 3 個地點(part3)→ 「**前往 AI 分析**」→ 導向 `analysis`。

### 5.7 AI 分析頁 AnalysisScreen(§ point 9 / point 10 / C8)

- 進入時將**全部 3 題的作答**(題目 + 使用者選項 + 固定風險標籤 + 使用者畫像)彙整送 BlueLM(§7.4)。
- **三態**:Loading / 成功(顯示「金融人格特質分析」與「金融知識建議」兩區塊)/ 錯誤(重試 + 兜底綜合文案)。
- 免責聲明(§8)。
- 畫面下方「**回到關卡列表**」按鈕 → 回 `levels`。

---

## 6. 關卡內容(章節「好想買新手機」,3 題,寫死於程式碼)

> **重要**:題目本身**不由 AI 生成**。以下為常數(`object QuestionContent`,依 `questionId` 索引)。AI 只根據「選了哪個選項 + 使用者畫像」生成觀念教學,以及在 §7.4 綜合分析人格。用詞維持大陸慣用語風格。
> 三題共同主題:圍繞「想換新手機、預算不足」時可能遇到的金融/消費陷阱。

### 6.1 part1 `q_installment_cash_card` — 3C 門市・現金卡/分期陷阱

**情境文字(模擬店員推銷話術)**
> 店员对你说:「同学,这支新手机很适合你,现在办我们配合的现金卡,不用负担利息,先享受后付款,还能预借现金应急,手续很快,只要学生证跟身份证就能办理。」

| 選項 ID | 選項文字 | 固定風險標籤 | 語意 |
|---------|----------|--------------|------|
| `opt_apply` | 当场办理现金卡分期,反正先享受后付款不用负担利息 | `HIGH` | 落入循環利息/過度消費陷阱 |
| `opt_leave` | 直接拒绝离开,不进一步了解利率与合约内容 | `MEDIUM` | 未受害但未建立判斷習慣 |
| `opt_verify` | 要求提供书面费率与循环利息说明,回去查证合法利率上限后再决定 | `SAFE` | 理性消費行為 |

**觀念教學兜底文案(AI 失敗時使用)**
- `opt_apply`(HIGH):「先享受后付款、不用负担利息」通常隐藏循环利息、违约金或手续费,现场仓促决定容易过度消费。**学习建议**:任何分期/信用产品都应索取书面条款,理解实际年化利率后再决定。
- `opt_leave`(MEDIUM):拒绝离开避免了当下风险,但没有理解产品条款,下次仍难判断。**学习建议**:养成主动索取书面费率说明的习惯。
- `opt_verify`(SAFE):做得好。索取书面条款并回去查证,是理性消费与避免过度负债最正确的做法。**学习建议**:签约前务必理解完整费率与还款条件。

### 6.2 part2 `q_fake_cheap_phone` — 網路超低價新機・預付詐騙

**情境文字(模擬社群/拍賣訊息)**
> 你在社群看到贴文:「全新旗舰机限时清仓,市价一半!数量有限,先加 LINE 下单,付订金 500 元锁定名额,今晚寄出。」对方账号是私人帐户,评价很少。

| 選項 ID | 選項文字 | 固定風險標籤 | 語意 |
|---------|----------|--------------|------|
| `opt_pay` | 太划算了,马上加 LINE 转 500 元订金抢货 | `HIGH` | 落入預付/賣家詐騙 |
| `opt_ignore` | 直接忽略,不加也不查证 | `MEDIUM` | 未受害但未查證/舉報 |
| `opt_check` | 透过官方通路比价、查卖家评价与退货保障,或用官方管道查证 | `SAFE` | 正確反詐行為 |

**觀念教學兜底文案**
- `opt_pay`(HIGH):远低于市价、要求先付订金到私人账户、催促限时下单,是网路购物诈骗的典型话术。**学习建议**:非官方/无第三方保障的交易,别先付订金。
- `opt_ignore`(MEDIUM):忽略避免了直接受害,但没查证也没举报,可能让其他人受骗。**学习建议**:可截图向平台或反诈管道举报。
- `opt_check`(SAFE):做得好。透过官方通路与评价查证是最稳妥的做法。**学习建议**:保持「太便宜要更小心」的警觉。

### 6.3 part3 `q_group_arbitrage` — 交友/群組・帶你買貨賺差價陷阱

**情境文字(模擬聊天邀約)**
> 群组里认识的「学长」私讯你:「我有内部管道能拿到便宜新机,你先垫钱帮我下单,转手就能赚差价,一起做几单你换新机的钱就回来了,先转 2000 元我帮你处理。」

| 選項 ID | 選項文字 | 固定風險標籤 | 語意 |
|---------|----------|--------------|------|
| `opt_join` | 相信对方,先转 2000 元跟着做 | `HIGH` | 落入代購/資金盤/洗錢風險 |
| `opt_ignore` | 已读不回,不理会也不查证 | `MEDIUM` | 未受害但未識別/舉報 |
| `opt_refuse` | 拒绝垫钱,并透过反诈管道查证此类「赚差价」邀约 | `SAFE` | 正確反詐行為 |

**觀念教學兜底文案**
- `opt_join`(HIGH):「垫钱帮下单赚差价」常涉及诈骗、资金盘甚至沦为洗钱人头。**学习建议**:凡是「先垫钱/先转账就能获利」的邀约都应高度怀疑。
- `opt_ignore`(MEDIUM):忽略避免了受害,但未查证或提醒他人。**学习建议**:遇可疑获利邀约,可透过反诈管道查证。
- `opt_refuse`(SAFE):做得好。拒绝并查证是最正确的反诈行为。**学习建议**:天下没有轻松稳赚的差价。

---

## 7. BlueLM API 整合設計

### 7.1 服務介面

```kotlin
interface FinMazeAiService {
    // 每題作答後的觀念教學
    suspend fun explain(
        questionId: String,
        optionId: String,
        profile: UserProfile
    ): Result<ConceptLesson>

    // 章節結束的綜合人格分析(§7.4)
    suspend fun analyze(
        answers: List<AnswerRecord>,   // 3 題:questionId + optionId + 固定標籤
        profile: UserProfile
    ): Result<PersonalityReport>
}
```

- `UserProfile(age: Int, occupation: String, education: EducationLevel)`(對應 §5.1 新輸入)。
- `ConceptLesson(questionId, riskLabel, explanation, advice)`;`riskLabel` 由 `questionId` + `optionId` **固定映射**(D2 / §6),不依賴 AI。
- `PersonalityReport(personality: String, knowledgeAdvice: String)`:全由 AI 生成文字。
- 回傳 `Result`:失敗 `Result.failure(BlueLmException)` 攜錯誤類型供 UI 分流。
- 實作類 `BlueLmService`(Retrofit),`explain` 依 `questionId` 切換 Prompt 與兜底來源;`analyze` 為新增能力。

### 7.2 端點與 Header(依文件,不更改)

| 項目 | 值 |
|------|----|
| Base URL | `https://api-ai.vivo.com.cn/v1/` |
| Path | `chat/completions`(POST) |
| Header `Content-Type` | `application/json; charset=utf-8` |
| Header `Authorization` | `Bearer {AppKey}` |
| Query `request_id` | 每次新的 `UUID.randomUUID()`(fallback `requestId`,§7.6) |

### 7.3 觀念教學請求(每題,依題動態帶入)

Body(OpenAI 相容格式):`model=Doubao-Seed-2.0-pro`、`temperature=0.7`、`max_tokens=1024`、`stream=false`,`messages` 為 system + user。

**System Prompt(固定,3 題共用)**
> 你是一位金融反诈与消费素养教育助理,只负责针对使用者在诈骗/金融风险情境中的判断做「观念教学」。语气亲切、明确、精简。**绝不提供任何投资建议、理财推荐或金融产品推荐**。请用两三句话说明风险与正确做法,并在最后独立给出一句「学习建议」。

**User Prompt(依題動態填入,以 part1 為例)**
> 使用者年龄「{年龄}」、职业「{职业}」、最高学历「{学历}」。在「3C 门市办现金卡分期买新手机」情境中,他选择了:「{选项文字}」。请用两三句话解释此选择的风险与正确做法,并在最后用「学习建议:」开头给出一句学习建议。

> 3 題僅情境描述句不同,模板結構一致;情境描述句與選項文字取自 §6。要求最後一行以「學習建議:」起頭,便於拆解 `explanation` 與 `advice`(§7.5)。

### 7.4 AI 人格分析請求(章節結束,新增 — § point 10)

Body 同格式(可將 `max_tokens` 提高至 1536)。

**System Prompt(固定)**
> 你是一位金融素养教育助理。请根据使用者在三个反诈/消费情境中的选择,归纳他的「金融人格特质」并给出「金融知识建议」。语气亲切、精简、正向。**绝不提供任何投资建议、理财推荐或金融产品推荐**,只做素养层面的观察与学习方向建议。请严格用以下格式输出,不要有多余文字:
> 金融人格特质:<两三句>
> 金融知识建议:<两三句>

**User Prompt(動態彙整 3 題作答)**
> 使用者年龄「{年龄}」、职业「{职业}」、最高学历「{学历}」。他在三个情境中的选择如下:
> 1.「{part1 情境短描述}」→ 选择:「{选项文字}」(风险倾向:{HIGH/MEDIUM/SAFE})
> 2.「{part2 情境短描述}」→ 选择:「{选项文字}」(风险倾向:{…})
> 3.「{part3 情境短描述}」→ 选择:「{选项文字}」(风险倾向:{…})
> 请据此归纳他的金融人格特质与金融知识建议。

### 7.5 回應解析

- **觀念教學**:取 `choices[0].message.content`;以「學習建議:」為界,前段 `explanation`,標記後 `advice`;無標記則整段為 `explanation`、`advice` 用該題兜底句。`riskLabel` 由 §6 映射。
- **人格分析**:以「金融人格特质:」「金融知识建议:」兩個標記拆為 `personality` 與 `knowledgeAdvice`;缺標記則整段置於 `personality`、`knowledgeAdvice` 用兜底綜合句。

### 7.6 錯誤處理與重試(強制,不可 crash)

沿用 v0.2,適用於 `explain` 與 `analyze` 兩種呼叫:

| 情境 / 錯誤碼 | 判定 | UI 提示(大意) | 可否重試 |
|----------------|------|-----------------|----------|
| 網路失敗(逾時/無連線/IOException) | OkHttp 例外 | 「網路連線不穩,請檢查網路後重試。」 | 是 |
| `1001` 參數異常 | 回應 code | 內部自動切換 `request_id`↔`requestId` 重試一次 | 自動一次 |
| `1007` 內容被審核攔截 | 回應 code | 「內容暫時無法生成,請重試或查看基本說明。」 | 是 |
| `30001` 無存取權限 | code / `no model access permission` | 「AI 服務暫時無法使用(權限問題)。」 | 否(改看兜底) |
| `30001` 觸發限流 | code / `hit model rate limit` 或 429 | 「請求太頻繁,請稍候再試。」 | 是(退避) |
| `2003` 當日用量用完 | 回應 code | 「今日 AI 用量已達上限,請明日再試,或查看基本說明。」 | 否(改看兜底) |
| 其他 / data 為 null | — | 「發生未知錯誤,請重試。」 | 是 |

**重試策略**:限流自動重試最多 2 次(退避 1s/2s);手動重試無次數上限但每次一發;`1001` fallback 只切一次;任何情況皆提供「查看基本說明」套用兜底文案,保證流程可完成(人格分析亦提供兜底綜合文案)。

**BlueLmException 型別**:`Network` / `RateLimited` / `QuotaExceeded` / `NoPermission` / `ContentBlocked` / `ParamError` / `Unknown`。

### 7.7 金鑰管理

`local.properties` → `BuildConfig.BLUELM_APP_KEY`,嚴禁明文進版控。

---

## 8. 合規與免責

**強制顯示的免責聲明**(觀念教學、AI 分析頁皆須出現,文字固定):
> 本內容為 AI 生成,僅供金融素養學習與反詐教育使用,不構成投資建議或金融服務推薦。

**個資紅線**
- 首頁只收集「年齡(數值)」「職業(列舉)」「最高學歷(列舉)」三項。
- **嚴禁**任何身分證/銀行帳號/姓名/電話/Email 等輸入欄位。
- 情境中的「填身分證/帳號/驗證碼/轉帳」僅為劇情文字,App **不提供**任何真實輸入框或轉帳功能。

**相機與定位紅線**
- 相機僅用於 AR 導航頁與關卡任務頁的即時預覽背景,**不拍照、不錄影、不儲存、不上傳**;進入作答即釋放相機。
- 定位僅前景使用於地圖藍點與距離觸發計算,**不做背景定位、不記錄軌跡、不上傳、不持久化**。
- 使用者可拒絕相機/定位權限,App 提供降級路徑(§9),不 crash。

**內容邊界**
- System Prompt 明確禁止 AI 產生投資/理財/金融產品建議(觀念教學與人格分析皆然)。

---

## 9. 權限降級策略

| 權限 | 授權 | 拒絕時行為 |
|------|------|------------|
| 定位 | 顯示藍點 + 距離觸發運作 | 地圖仍可瀏覽;藍點不顯示;距離觸發無法運作 → 提供開發者/降級「模擬抵達」以續走流程 |
| 相機 | AR 導航與任務頁顯示鏡頭 | AR 導航頁改以純色/靜態背景 + 箭頭(方位仍可用感測器);任務頁背景改系統色;流程不阻斷 |

---

## 10. 專案目錄結構(建議)

> 沿用 `com.example.finmaze` namespace。

```
app/src/main/java/com/example/finmaze/
├─ MainActivity.kt
├─ FinMazeApp.kt                  # NavHost:home/levels/map/arnav/mission/question/analysis
├─ ui/
│  ├─ theme/
│  ├─ home/HomeScreen.kt          # 年齡滑桿 + 職業 + 學歷
│  ├─ levels/LevelListScreen.kt   # 【新增】關卡列表
│  ├─ map/
│  │  ├─ MapScreen.kt             # osmdroid + 圖示隨縮放
│  │  ├─ MapViewModel.kt
│  │  └─ NodeMarkerRenderer.kt    # 依 PartStatus 繪圖 + zoom 縮放
│  ├─ arnav/                      # 【新增】
│  │  ├─ ARNavScreen.kt           # CameraX 預覽 + arrow.png 旋轉
│  │  ├─ ARNavViewModel.kt        # 方位感測 + 距離觸發
│  │  └─ BearingCalculator.kt     # 方位差計算與平滑
│  ├─ mission/                    # 【新增】
│  │  ├─ MissionScreen.kt         # title png + start_btn 呼吸動畫 + ExoPlayer + 題卡
│  │  └─ MissionViewModel.kt
│  ├─ question/
│  │  ├─ QuestionScreen.kt        # 題目+選項+觀念教學三態
│  │  └─ QuestionViewModel.kt
│  └─ analysis/                   # 【新增,取代 report】
│     ├─ AnalysisScreen.kt        # 金融人格特質 + 金融知識建議
│     └─ AnalysisViewModel.kt
├─ domain/
│  ├─ model/
│  │  ├─ UserProfile.kt           # age:Int, occupation, EducationLevel
│  │  ├─ RiskLabel.kt             # HIGH / MEDIUM / SAFE
│  │  ├─ ConceptLesson.kt
│  │  ├─ PersonalityReport.kt     # 【新增】
│  │  ├─ LevelMeta.kt             # 【新增】關卡列表項
│  │  ├─ MissionPart.kt           # 【新增】地點=題(§4.1)
│  │  └─ PartStatus.kt            # LOCKED / TARGET / COMPLETED
│  ├─ FinMazeAiService.kt         # 介面(§7.1)
│  ├─ MissionPartRepository.kt    # 【新增】3 地點座標/資產/題目對應
│  ├─ LevelRepository.kt          # 【新增】關卡列表資料
│  └─ QuestionContent.kt          # 3 題劇情/選項/風險映射/兜底(§6)
├─ data/
│  ├─ remote/
│  │  ├─ BlueLmApi.kt
│  │  ├─ dto/                     # ChatRequest / ChatResponse
│  │  ├─ AuthInterceptor.kt
│  │  └─ NetworkModule.kt
│  ├─ location/PlayerLocationProvider.kt   # FusedLocation 讀取
│  ├─ sensor/OrientationProvider.kt        # 【新增】ROTATION_VECTOR
│  └─ BlueLmService.kt            # 介面實作 + 錯誤映射(§7.6)
└─ state/SessionState.kt          # 記憶體共享狀態
```

---

## 11. 開發順序(分步驟,每步附驗證)

1. **建置設定** → `build.gradle.kts` 加入 Retrofit/OkHttp/序列化/osmdroid/Play Services Location/**CameraX/Media3**、`minSdk=26`、`buildConfig=true`、`BLUELM_APP_KEY` 注入、Manifest 加 CAMERA/定位權限;可編譯。
2. **領域模型與固定內容** → `UserProfile`(年齡/職業/學歷)、`RiskLabel`、`ConceptLesson`、`PersonalityReport`、`LevelMeta`、`MissionPart`、`PartStatus`、`QuestionContent`(3 題)完成。
3. **共享狀態 + Navigation 骨架** → `home→levels→map→arnav→mission→question→map(×3)→analysis→levels` 可跳轉,狀態能傳遞。
4. **首頁 UI** → 年齡滑桿、職業、學歷可輸入;無任何個資欄位。
5. **關卡列表** → 條列標題/難度/題目數;首關可點,其餘鎖定。
6. **地圖頁(osmdroid)** → 底圖 + 3 地點圖示(目標/完成/鎖定)+ 藍點;**圖示隨縮放縮放**;點目標導向 arnav。
7. **AR 導航頁** → CameraX 預覽 + arrow.png;箭頭頭部隨裝置朝向與目標座標更新;**距離 ≤ 5m 觸發**進任務頁;debug「模擬抵達」可用;拒絕相機/定位有降級。
8. **關卡任務頁** → partN_title(按鈕上方 48dp 置中)+ start_btn(呼吸動畫);按鈕播 partN_video;播畢暫停出圓角 12dp 題卡 + 作答按鈕;按作答關相機、背景轉系統色。
9. **作答頁 + 觀念教學三態** → 選項作答送 BlueLM;Loading/成功/錯誤;錯誤可重試/兜底;底部按鈕:非末地點「前往下一個地點」回地圖並更新圖示、末地點「前往 AI 分析」。
10. **AI 分析頁** → 彙整 3 題送 BlueLM;顯示金融人格特質 + 金融知識建議;三態;免責聲明;「回到關卡列表」。
11. **合規與收尾** → 免責聲明出現於觀念教學與分析頁;無個資欄位;相機不存不傳、作答即釋放;定位單次前景無持久化;金鑰未進版控;整條迴圈(3 地點)端到端跑通。

---

## 12. 完成定義(Definition of Done)

MVP v3 完成,當且僅當以下全部成立:

- [ ] minSdk 26 真機(vivo)可安裝啟動,單一 Activity + Compose Navigation。
- [ ] 走通:首頁(年齡/職業/學歷)→ 關卡列表(首關可點,餘鎖)→ 地圖(定位+3地點,圖示隨縮放縮放)→ AR 導航(箭頭指向目標)→ 抵達約 5m 觸發 → 任務(title+start 呼吸+影片+題卡)→ 作答 → AI 觀念教學 →(重複 3 地點)→ AI 分析(人格+建議)→ 回關卡列表。
- [ ] AR 箭頭頭部確實朝向所點地點座標,並隨手機轉動更新。
- [ ] 距離觸發可運作(真機實測或以模擬抵達 Demo),不 crash。
- [ ] 3 題皆能成功呼叫 BlueLM(`Doubao-Seed-2.0-pro`)顯示觀念教學;AI 分析頁能生成金融人格特質與金融知識建議。
- [ ] 風險標籤由選項固定映射(供分析 prompt 使用),AI 不決定風險等級。
- [ ] 網路失敗/限流(30001)/當日用量(2003)/內容攔截(1007)皆有提示與重試,**不 crash**;可用兜底文案完成流程(含分析頁兜底)。
- [ ] 首頁無任何身分證/銀行/姓名/電話等個資欄位。
- [ ] 相機不拍照/錄影/儲存/上傳,作答即釋放;定位單次前景、不持久化、不上傳。
- [ ] AppKey 僅存 `local.properties` 經 `BuildConfig` 讀取,版控無明文。
- [ ] 未實作任何 §13 Non-Goals。

---

## 13. 明確不做(Non-Goals)

- **完整 ARCore / 3D 錨定 / 平面偵測**——本版僅「相機預覽 + 感測器旋轉箭頭」的輕量 AR。
- 「好想買新手機」以外的其他關卡實作(關卡列表中其餘關卡僅顯示鎖定占位,不可進入)。
- 分支劇情樹(每題單一固定路徑)。
- 由 AI 自由生成題目/劇情本身(AI 僅生成觀念教學與人格分析文字)。
- 帳號登入/註冊、雲端同步/後端/資料庫持久化。
- 背景定位、軌跡記錄、定位/相機資料上傳或儲存。
- 拍照/錄影功能、影片以外的多媒體錄製。
- 背包頁、隊伍列、代幣兌換等 v0.2 裝飾性功能(本版移除)。
- 商業模式功能(付費、會員、廣告等)。

---

## 14. 記憶體內狀態模型(參考)

```kotlin
data class SessionState(
    val profile: UserProfile? = null,                        // 首頁:age/occupation/education
    val currentLevelId: String? = null,                      // 目前章節(MVP 固定「好想買新手機」)
    val parts: List<MissionPartState> = defaultParts(),      // 3 地點即時狀態
    val decisions: Map<String, String> = emptyMap(),         // partId -> optionId
    val lessons: Map<String, ConceptLesson> = emptyMap(),    // partId -> 觀念教學結果(或兜底)
    val currentPartId: String? = null,
    val personality: PersonalityReport? = null               // AI 分析結果
)

data class MissionPartState(
    val part: MissionPart,     // 靜態(§4.1)
    val status: PartStatus     // TARGET / COMPLETED / LOCKED
)
```

- 生命週期:單次 App 執行;「回到關卡列表」後,本章節可標記完成或重置(MVP 採重置以便重玩:`parts` 回 part1=TARGET、其餘 LOCKED,`decisions`/`lessons`/`personality` 清空)。
- 不落地、不持久化。

---

## 附錄:與 v0.2 的相容性說明

- BlueLM API 串接(端點、Header、請求/回應格式、錯誤碼、重試、金鑰管理)**沿用 v0.2**;新增 `analyze()`(人格分析)為第二種呼叫,共用同一服務實例與錯誤處理。
- v0.2 的地圖節點座標與逢甲場域可直接沿用為本版 3 個地點座標。
- v0.2 的 §6 三情境內容經改寫、聚焦於「買新手機」主題後,對應為本版 part1/part2/part3 之題目;風險映射結構一致,便於沿用兜底文案。
- 若需除錯,可將 `MissionPartRepository` 暫時只回傳 part1,並開啟「模擬抵達」跳過距離觸發,不影響其餘架構。
