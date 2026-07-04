# 財智迷宮 FinMaze — 技術規格書 v2 (SPEC v2)

> 版本:v0.2(MVP / 比賽用垂直切片 — 逢甲大學實境地圖版)
> 前版:`SPEC.md`(v0.1,單一固定關卡、純文字劇情、無地圖)
> 對接文件:`BlueLM_API_Reference.md`(位於**專案根目錄**,非 `docs/`)
> 本文件僅為技術規格,**不含實作程式碼**。實作將依本 SPEC 分步進行。

---

## 0. 相對於 v0.1 的變更摘要

| # | 項目 | v0.1(SPEC.md) | v0.2(本文件) | 決策依據 |
|---|------|----------------|----------------|----------|
| C1 | 關卡數量 | 單一固定關卡 | **3 個固定關卡**(打工陷阱／投資詐騙／分期付款陷阱) | 使用者要求「跑完一組故事線」 |
| C2 | 地圖功能 | 明確排除(Non-Goal) | **新增地圖頁**,以 osmdroid 顯示玩家定位＋節點圖標 | 使用者要求「實境解謎與闖關」的體驗 |
| C3 | 到站判定 | 不適用 | **僅視覺判定**:點擊節點圖標即可進入任務,不做距離門檻 | MVP 先求跑通,距離門檻列為進階選項 |
| C4 | 場景設定 | 未指定地點 | **逢甲大學校園**(以真實校園地標包裝劇情與地圖節點) | 使用者指定以逢甲大學為場地 |
| C5 | 遊戲化 UI | 無 | **新增頂部隊伍列(裝飾)＋背包頁(收集知識卡)** | 使用者要求更有「闖關收集」的沉浸感 |
| C6 | 素養報告彙總方式 | 單一決策的簡易小結 | **簡易條列 3 筆節點結果**,不做維度小計 | 使用者確認先求簡單,維度化留待下版 |
| C7 | 用詞風格 | 大陸慣用語(如「身份证号」「银行卡号」) | **維持大陸慣用語風格**,場景包裝套用逢甲但文字語感不變 | 使用者明確指示保留原用詞習慣 |

以下三項延續 v0.1 的待確認決策,**維持不變**:

| # | 議題 | 本 SPEC 採用(維持 v0.1) |
|---|------|----------------------------|
| D1 | `minSdk` | **26** |
| D2 | 風險等級來源 | 選項固定映射;AI 僅生成解說文字與學習建議 |
| D3 | AI 呼叫失敗時的知識卡頁 | 錯誤提示 + 重試按鈕 + 每選項預寫兜底文案,流程仍可走完 |

其他已自行處理、不需決策的項目:
- **model 名稱**:依 brief 與文件固定用 `Doubao-Seed-2.0-pro`,不自行更改。
- **`request_id` / `requestId`**:預設帶 `request_id`;若回 `1001` 則改 `requestId` 重試(見 §7.5)。
- **地圖 SDK**:採用 **osmdroid**(OpenStreetMap Android 套件),免金鑰、免審核,符合零成本 MVP 原則。
- **座標精確度**:本文件 §5 所列逢甲大學節點座標為**依校園整體地理配置估算之概略值**,非實測數據,實作前建議以 Google Maps 或現場定位覆核。

---

## 1. 專案定位

**財智迷宮 FinMaze** 是一款金融反詐教育 App。使用者在地圖上探索**逢甲大學校園**的 3 個任務節點,每個節點對應一則模擬詐騙/金融風險情境,使用者閱讀情境並做出判斷選擇,系統立即以藍心大模型(BlueLM)生成風險解說,完成全部節點後產生一頁素養小結。

**MVP 唯一要證明的事**:
> 「**地圖探索 + AI 生成情境解說 + 使用者判斷 + 即時反饋**」的完整迴圈能在真機上跑通,並具備「實境闖關」的體驗雛形。

本 MVP 只實作**一條固定路線、3 個固定節點**,不做分支劇情樹,不追求內容廣度或視覺完整度——地圖、背包、隊伍列皆做到「能表現核心概念」即可。

---

## 2. 技術棧

| 層面 | 選型 | 說明 |
|------|------|------|
| 語言 | Kotlin | — |
| UI | Jetpack Compose | 單一 Activity + Compose Navigation |
| 架構 | MVVM | ViewModel + `StateFlow` 驅動 UI |
| 網路 | Retrofit + OkHttp | 對接 BlueLM `/v1/chat/completions` |
| JSON | kotlinx.serialization(建議) | 序列化請求 / 反序列化回應 |
| 非同步 | Kotlin Coroutines | ViewModel `viewModelScope` |
| **地圖** | **osmdroid**(`org.osmdroid:osmdroid-android`) | 顯示 OpenStreetMap 底圖、玩家定位、節點圖標;**免 API Key** |
| **定位** | `FusedLocationProviderClient`(Play Services Location) | 取得玩家目前位置以在地圖上顯示藍點;**不做距離門檻判斷、不記錄軌跡** |
| 資料儲存 | **無資料庫**;純記憶體狀態 | App 關閉即清空 |
| minSdk | **26**(見 D1) | osmdroid 與定位權限皆相容 |
| 金鑰管理 | `local.properties` → `BuildConfig` | 僅 `BLUELM_APP_KEY` 需要;osmdroid 無需金鑰 |

**明確不使用**:資料庫(Room/SQLite/DataStore)、Google Maps SDK(改用免金鑰的 osmdroid)、語音辨識、任何雲端登入/後端服務、GPS 距離到站門檻(v2 暫不做,見 §11)。

### 2.1 新增權限(AndroidManifest.xml)

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.INTERNET" />
```

- 定位權限僅用於在地圖頁顯示玩家目前位置的藍點,**不做背景定位、不持久化座標、不上傳伺服器**。
- 首次進入地圖頁時以 Android 標準執行時權限流程請求;使用者拒絕時,地圖仍可瀏覽節點圖標,僅不顯示玩家定位藍點(不阻斷主流程)。

---

## 3. MVP 範圍與使用者流程

### 3.1 使用者流程(單一固定路線,含 3 節點)

```
[首頁 Home]
  輸入:年齡段 + 金融知識水平
        │  點「開始」
        ▼
[地圖頁 Map]
  osmdroid 底圖 + 玩家定位藍點 + 3 個節點圖標(逢甲夜市/圖書館區/宿舍區)
  節點狀態:🔒未解鎖(需先完成前一節點) / 🔓可進入 / ✅已完成
        │  點擊「可進入」節點圖標
        ▼
[劇情決策頁 Scenario(nodeId)]
  顯示該節點固定情境文字 + 3 個選項
        │  使用者選擇一個選項
        ▼
[知識卡頁 KnowledgeCard(nodeId)]
  呼叫 BlueLM → 顯示風險解說 + 學習建議(載入中/成功/錯誤三態)
  完成後將「知識卡」存入背包
        │  點「返回地圖」
        ▼
  回到 [地圖頁],該節點標記✅,下一節點解鎖🔓
        │  (重複進入下一節點,共 3 次)
        ▼
  3 個節點皆完成
        ▼
[素養報告頁 Report]
  簡易條列 3 筆節點結果(情境名稱＋選擇＋風險等級) + 免責聲明
        │  可切換查看 [背包頁 Backpack]
        │  點「重新開始」
        ▼
  回到 [首頁],狀態清空,地圖節點重新鎖定
```

### 3.2 導航路由(Compose Navigation)

| Route | 畫面 | 進入條件 |
|-------|------|----------|
| `home` | 首頁 | App 啟動起點 |
| `map` | 地圖頁 | 首頁填妥後;每次節點完成後返回 |
| `scenario/{nodeId}` | 劇情決策頁 | 地圖頁點擊「可進入」節點 |
| `card/{nodeId}` | 知識卡頁 | 劇情頁選定選項後 |
| `report` | 素養報告頁 | 3 個節點皆完成後,由地圖頁觸發 |
| `backpack` | 背包頁 | 地圖頁或報告頁皆可進入(次要路徑,不影響主流程) |

「重新開始」= 清空共享狀態並 `popBackStack` 回 `home`,所有節點狀態重置為 `LOCKED`(第一個節點除外,重置為 `UNLOCKED`)。

---

## 4. 地圖模組設計

### 4.1 節點資料模型

```kotlin
enum class NodeStatus { LOCKED, UNLOCKED, COMPLETED }

data class MissionNode(
    val id: String,
    val title: String,          // 地圖圖標下方顯示的節點名稱
    val latitude: Double,
    val longitude: Double,
    val order: Int,              // 解鎖順序,1 起算
    val scenarioId: String       // 對應 §6 的情境內容
)
```

### 4.2 逢甲大學節點座標(概略值,待現場覆核)

| 節點順序 | 節點 ID | 標題(地圖顯示) | 場景包裝 | 概略座標 |
|---|---|---|---|---|
| 1 | `node_night_market` | 逢甲夜市・打工陷阱 | 逢甲夜市入口一帶 | `24.1804, 120.6459` |
| 2 | `node_library` | 圖書館・投資陷阱 | 校內圖書館/教學大樓區 | `24.1793, 120.6465` |
| 3 | `node_dorm` | 學生宿舍・分期陷阱 | 學生宿舍區(復興校區一帶) | `24.1774, 120.6494` |

> ⚠️ 上述座標為依逢甲大學(台中市西屯區文華路100號)整體校園配置估算之概略值,**非實測 GPS 數據**。實作前建議以 Google Maps 手動 drop pin 或現場走訪 GPS 記錄核對後,寫入 `MissionNodeRepository` 的常數。

### 4.3 解鎖邏輯(僅視覺判定,見 D-C3)

- 節點 1 預設 `UNLOCKED`,節點 2、3 初始為 `LOCKED`。
- 完成節點 N 的知識卡頁後,節點 N 狀態更新為 `COMPLETED`,節點 N+1 狀態更新為 `UNLOCKED`。
- **不做玩家與節點之間的實際距離判斷**——只要節點狀態為 `UNLOCKED` 或 `COMPLETED`,地圖上點擊該圖標即可進入 `scenario/{nodeId}`;`LOCKED` 節點圖標可見但點擊無反應(或顯示「請先完成前一個任務」提示)。
- **進階選項(本版不做,列為 stretch goal)**:若時間允許,可加入「玩家與節點座標距離 ≤ 50 公尺才能點擊進入」,並提供開發者模式開關以便非現場測試時跳過距離檢查。

### 4.4 地圖畫面互動

- 底圖:osmdroid `MapView`,初始鏡頭置中於逢甲大學校園範圍(可涵蓋 3 個節點)。
- 玩家定位:藍點 Marker,依 `FusedLocationProviderClient` 的 `lastLocation` 更新(單次讀取即可,不需即時 tracking)。
- 節點 Marker:依 `NodeStatus` 顯示不同圖示樣式(鎖頭/發光/打勾),點擊觸發導航。
- 頂部保留簡易資訊列(見 §5.2)。

---

## 5. 畫面規格

> 通用:採 Material3;主色/字體沿用專案預設 Theme;地圖頁與其餘頁面共用頂部資訊列。

### 5.1 首頁 HomeScreen

同 v0.1 SPEC §5.1,不變:
- 年齡段(單選):`高中生` / `大學生` / `研究生` / `其他`
- 金融知識水平(單選):`初級` / `中級` / `進階`
- 「開始挑戰」按鈕 → 寫入 `UserProfile` → 導向 `map`
- **合規紅線**:嚴禁任何身分證/銀行帳號/姓名/電話/Email 等個資輸入欄位

### 5.2 地圖頁 MapScreen(新增)

**UI 元素**
- 頂部**裝飾性資訊列**:隊伍名稱(固定文案,如「冒險者小隊」,不可編輯)+ 進度顯示(如「已完成 1/3」,以圖示呈現,無真實貨幣兌換意義)
- osmdroid `MapView`:玩家定位藍點 + 3 個節點圖標
- 節點圖標點擊 → 若 `UNLOCKED`/`COMPLETED` 則導向 `scenario/{nodeId}`(`COMPLETED` 節點可重新查看,但不重新呼叫 AI,直接顯示已快取的知識卡內容);若 `LOCKED` 則彈出提示
- 右上角或底部提供「背包」與「素養報告」入口圖標(素養報告僅在 3 節點皆完成後才可點擊)

**行為**
- 進入地圖頁時請求定位權限(若尚未授權);拒絕不阻斷,僅不顯示藍點。
- 地圖鏡頭與節點資料由 `MapViewModel` 提供,依 `SessionState.nodes` 的即時狀態渲染。

### 5.3 劇情決策頁 ScenarioScreen

同 v0.1 SPEC §5.2 的呈現邏輯,差異在於**依 `nodeId` 動態載入對應情境內容**(見 §6):
- 情境卡片:顯示該節點固定劇情文字(視覺上呈現為「一則收到的訊息/對話」)
- 三個選項按鈕,**不顯示**風險等級(避免劇透)
- 使用者點任一選項 → 記錄 `SessionState.decisions[nodeId] = selectedOptionId` → 導向 `card/{nodeId}`

### 5.4 知識卡頁 KnowledgeCardScreen

同 v0.1 SPEC §5.3 的三態 UI(Loading/Success/Error),差異:
- 呼叫 BlueLM 時依 `nodeId` 帶入對應的情境摘要與選項文字(見 §7.3 Prompt 模板的動態變數)
- `Success` 狀態下,除原有的風險等級/解說/建議/免責聲明外,新增「已收錄至背包」提示,並將該筆 `RiskExplanation` 存入 `SessionState.backpackItems`
- 按鈕由「查看素養報告」改為「**返回地圖**」;僅當這是第 3(最後)個節點完成時,才同時顯示「查看素養報告」按鈕

### 5.5 背包頁 BackpackScreen(新增,次要路徑)

**目的**:裝飾性收集回饋,呼應「闖關收集」的沉浸感,不影響主要判斷邏輯。

**UI 元素**
- 以卡片網格呈現已收錄的知識卡(對應已完成節點),每張卡片顯示:節點標題、固定風險等級標籤、簡短的解說摘要(可截斷)
- 尚未完成的節點對應位置顯示灰階「未收集」佔位卡片
- 無需互動邏輯,僅供瀏覽;點擊卡片可展開查看完整解說與學習建議(重用 KnowledgeCard 的呈現元件)

### 5.6 素養報告頁 ReportScreen

**目的**:簡易結果彙總,收束整個迴圈。

**UI 元素**
- 標題:「你的反詐素養小結」
- 使用者畫像摘要(年齡段/金融知識水平)
- **簡易條列 3 筆節點結果**(依 C6 決策,不做維度小計):
  ```
  1. 逢甲夜市・打工陷阱 → 你的選擇:「XXX」 → 風險等級:高風險
  2. 圖書館・投資陷阱   → 你的選擇:「XXX」 → 風險等級:正確示範
  3. 學生宿舍・分期陷阱 → 你的選擇:「XXX」 → 風險等級:中風險
  ```
- 免責聲明(見 §8)
- 「查看背包」按鈕(次要)
- 「重新開始」按鈕 → 清空狀態回首頁,地圖節點重新鎖定

> 報告頁不再發起 AI 呼叫,沿用各節點知識卡頁已生成的結果彙總即可。

---

## 6. 關卡內容(3 個固定情境,寫死於程式碼)

> **重要**:劇情本身**不由 AI 生成**。以下文字為常數(`object ScenarioContent`,依 `scenarioId` 索引)。AI 只根據「選了哪個選項 + 使用者畫像」生成解說。用詞維持原 SPEC 大陸慣用語風格。

### 6.1 節點① `scenario_night_market_job_scam` — 逢甲夜市・打工陷阱

**情境文字(模擬 LINE/社群邀約訊息)**

> 【逢甲夜市急聘兼職】同学你好,本店急聘兼职人员,日结现金,时薪 280 元,工作轻松!因名额有限,请先加店长 LINE 帮你安排排班,并缴纳 200 元「工作服与培训保证金」,做满 7 天全额退还。名额剩 3 位,尽快联系哦!

**三個選項**

| 選項 ID | 選項文字 | 固定風險等級 | 語意 |
|---------|----------|--------------|------|
| `opt_pay_deposit` | 加对方 LINE,转账缴纳 200 元保证金,尽快抢到名额 | `HIGH` | 直接落入預收費詐騙陷阱 |
| `opt_ignore` | 直接忽略,不加好友也不查证 | `MEDIUM` | 雖未受害,但錯失查證/舉報 |
| `opt_verify_official` | 透过学校就业辅导组或正式征才网站核实该商家与职缺是否存在 | `SAFE` | 正確反詐行為 |

**知識卡兜底文案(AI 失敗時使用)**

- `opt_pay_deposit`(HIGH):此选择风险极高。正规雇主不会要求员工预先支付保证金或培训费才能上工,这是「预收费诈骗」的典型话术。**学习建议**:任何要求「先付款才能开始工作」的兼职邀约,一律先透过学校就业辅导资源查证。
- `opt_ignore`(MEDIUM):忽略虽然避免了直接受害,但无法确认商家真伪,也错失了向学校反映、提醒同学的机会。**学习建议**:遇到可疑兼职讯息,主动查证比单纯忽略更能保护自己与他人。
- `opt_verify_official`(SAFE):做得好。透过学校官方就业辅导管道查证是面对此类邀约最正确的反诈行为。**学习建议**:保持「不预付、先查证」的求职习惯。

### 6.2 節點② `scenario_dating_investment_scam` — 圖書館・投資陷阱(交友軟體殺豬盤)

**情境文字(模擬聊天紀錄節選)**

> 你透过交友软件认识的「学长」聊了一个月,感情升温后他说:「我最近在玩一个虚拟货币平台,每天都稳赚不赔,我带你一起做,你先存 1000 元试试看,我把出入金截图发给你看」,并附上一个 App 下载连结与一个私人收款账户。

**三個選項**

| 選項 ID | 選項文字 | 固定風險等級 | 語意 |
|---------|----------|--------------|------|
| `opt_transfer_invest` | 相信对方,下载连结并转账 1000 元试单 | `HIGH` | 落入「殺豬盤」情感詐騙陷阱 |
| `opt_ignore` | 直接已读不回,不理会也不查证 | `MEDIUM` | 雖未受害,但未識別/舉報詐騙模式 |
| `opt_verify_official` | 拒绝转账,并透过 165 反诈骗咨询专线或金融监理机关查询该平台是否合法 | `SAFE` | 正確反詐行為 |

**知識卡兜底文案(AI 失敗時使用)**

- `opt_transfer_invest`(HIGH):此选择风险极高。交友软件认识不久就推荐「稳赚不赔」的投资、要求下载不明 App 或转账到私人账户,是「杀猪盘」的典型套路。**学习建议**:感情与投资应分开判断,任何「稳赚保证」的投资邀约都值得高度怀疑。
- `opt_ignore`(MEDIUM):忽略避免了直接受害,但没有进一步查证或举报,可能让其他同学持续受骗。**学习建议**:遇到可疑投资邀约,可透过 165 反诈骗专线查证并协助提醒身边的人。
- `opt_verify_official`(SAFE):做得好。透过官方反诈骗专线或金融监理机关查证是识别投资诈骗最正确的做法。**学习建议**:保持「天下没有稳赚不赔的投资」的警觉心。

### 6.3 節點③ `scenario_installment_cash_card_trap` — 學生宿舍・分期陷阱

**情境文字(模擬 3C 店員推銷話術)**

> 店员对你说:「同学,这支手机很适合你,现在办我们配合的现金卡,不用负担利息,先享受后付款,现金卡还能直接刷卡、预借现金应急,手续很快,只要学生证跟身份证就能办理。」

**三個選項**

| 選項 ID | 選項文字 | 固定風險等級 | 語意 |
|---------|----------|--------------|------|
| `opt_apply_cash_card` | 当场办理现金卡分期,觉得反正先享受后付款不用负担利息 | `HIGH` | 落入循環利息/過度消費陷阱 |
| `opt_ignore` | 直接拒绝离开,不进一步了解利率与合约内容 | `MEDIUM` | 雖未受害,但未建立完整判斷習慣 |
| `opt_verify_official` | 要求店员提供书面费率与循环利息说明,回去查证合法利率上限后再决定 | `SAFE` | 正確理性消費行為 |

**知識卡兜底文案(AI 失敗時使用)**

- `opt_apply_cash_card`(HIGH):此选择风险较高。「先享受后付款、不用负担利息」的说法通常隐藏循环利息、违约金或其他手续费,现场仓促决定容易造成过度消费。**学习建议**:任何分期/信用产品都应索取书面条款,理解实际年化利率后再决定。
- `opt_ignore`(MEDIUM):拒绝离开虽然避免了当下风险,但没有完整理解产品条款,下次遇到类似推销仍可能难以判断。**学习建议**:养成主动索取书面费率说明的习惯,即使当下不办理也能学习判断依据。
- `opt_verify_official`(SAFE):做得好。要求书面条款并回去查证,是理性消费与避免过度负债最正确的做法。**学习建议**:签署任何分期/信贷合约前,务必理解完整费率与还款条件。

---

## 7. BlueLM API 整合設計

### 7.1 服務介面(抽象,支援多節點)

```kotlin
interface RiskExplanationService {
    suspend fun explain(
        scenarioId: String,
        optionId: String,
        profile: UserProfile
    ): Result<RiskExplanation>
}
```

- `UserProfile(ageGroup: AgeGroup, financeLevel: FinanceLevel)`
- `RiskExplanation(scenarioId: String, riskLevel: RiskLevel, explanation: String, advice: String)`
  - `riskLevel` 由 `scenarioId` + `optionId` **固定映射**取得(見 D2 / §6 各節點對照表),不依賴 AI。
  - `explanation` / `advice` 來自 AI `choices[0].message.content` 解析(見 §7.4)。
- 回傳 `Result`:成功 `Result.success`;失敗 `Result.failure(BlueLmException)`,攜帶錯誤類型供 UI 分流。
- 實作類 `BlueLmRiskExplanationService`(Retrofit 版),對 3 個節點共用同一支服務,僅依 `scenarioId` 切換 Prompt 內容與兜底文案來源。

### 7.2 端點與 Header(依文件,不更改)

| 項目 | 值 |
|------|----|
| Base URL | `https://api-ai.vivo.com.cn/v1/` |
| Path | `chat/completions`(POST) |
| Header `Content-Type` | `application/json; charset=utf-8` |
| Header `Authorization` | `Bearer {AppKey}` |
| Query `request_id` | 每次請求一個新的 `UUID.randomUUID()`(fallback `requestId`,見 §7.5) |

### 7.3 請求 Body(OpenAI 相容格式,依節點動態帶入變數)

```json
{
  "model": "Doubao-Seed-2.0-pro",
  "messages": [
    { "role": "system", "content": "<system prompt>" },
    { "role": "user",   "content": "<user prompt>" }
  ],
  "temperature": 0.7,
  "max_tokens": 1024,
  "stream": false
}
```

**System Prompt(固定,3 節點共用)**

> 你是一位金融反诈教育助理,只负责针对使用者在诈骗/金融风险情境中的判断做「风险解说」。语气亲切、明确、精简。**绝不提供任何投资建议、理财推荐或金融产品推荐**。请用两三句话说明风险与正确做法,并在最后独立给出一句「学习建议」。

**User Prompt(依節點動態填入,以節點①為例)**

> 使用者是「{年龄段}」、金融知识为「{水平}」。在「逢甲夜市打工邀约」情境中,他选择了:「{选项文字}」。请用两三句话解释此选择的风险与正确做法,并在最后用「学习建议:」开头给出一句学习建议。

> 3 個節點僅情境描述句(「在『XXX』情境中」)不同,其餘模板結構一致;每節點對應的情境描述句與選項文字取自 §6 常數表。User Prompt 明確要求最後一行以「學習建議:」起頭,便於拆解 `explanation` 與 `advice`(見 §7.4)。

**JSON 函式庫**:建議 **kotlinx.serialization**(與 Kotlin/Compose 生態一致)。

### 7.4 回應解析

- 取 `choices[0].message.content`(String)。
- 拆解:以「學習建議:」為界,前段為 `explanation`,該標記之後為 `advice`;若無法找到標記,則整段作為 `explanation`,`advice` 給該節點固定預設句。
- `riskLevel` 不從回應取得,由 `scenarioId` + `optionId` 映射(§6)。

### 7.5 錯誤處理與重試(強制,不可 crash)

沿用 v0.1 SPEC §6.5 全部內容,不變:

**錯誤分類 → UI 文案**

| 情境 / 錯誤碼 | 判定 | UI 提示(大意) | 可否重試 |
|----------------|------|-----------------|----------|
| 網路失敗(逾時 / 無連線 / IOException) | OkHttp 例外 | 「網路連線不穩,請檢查網路後重試。」 | 是 |
| `1001` 參數異常 | 回應 code | 內部自動:切換 `request_id`↔`requestId` 重試一次;仍失敗才顯示錯誤 | 自動一次 |
| `1007` 內容被審核攔截 | 回應 code | 「內容暫時無法生成,請重試或直接查看基本說明。」 | 是 |
| `30001` 無存取權限 | 回應 code / msg `no model access permission` | 「AI 服務暫時無法使用(權限問題)。」 | 否(提示改看兜底) |
| `30001` 觸發限流 | 回應 code / msg `hit model rate limit` 或 429 | 「請求太頻繁,請稍候再試。」 | 是(見退避) |
| `2003` 當日用量用完 | 回應 code | 「今日 AI 用量已達上限,請明日再試,或查看基本說明。」 | 否(提示改看兜底) |
| 其他 / data 為 null | — | 「發生未知錯誤,請重試。」 | 是 |

**重試策略**:限流最多自動重試 2 次(遞增退避 1s/2s);手動重試無次數上限但每次僅一發請求;`1001` 命名 fallback 只切換一次;任何情況都提供「仍要繼續(查看基本說明)」套用該節點兜底文案(§6),保證流程可完成。

**BlueLmException 型別**:`Network` / `RateLimited` / `QuotaExceeded` / `NoPermission` / `ContentBlocked` / `ParamError` / `Unknown`。

### 7.6 金鑰管理

同 v0.1,不變:`local.properties` → `BuildConfig.BLUELM_APP_KEY`,嚴禁明文進版控。

---

## 8. 合規與免責

**強制顯示的免責聲明**(知識卡頁、素養報告頁皆須出現,文字固定):
> 本內容為 AI 生成,僅供金融素養學習與反詐教育使用,不構成投資建議或金融服務推薦。

**個資紅線**
- 首頁**只收集**「年齡段」「金融知識水平」兩項列舉值。
- **嚴禁**任何身分證 / 銀行帳號 / 姓名 / 電話 / Email 等輸入欄位。
- 情境中的「填身分證/帳號/驗證碼」僅為劇情文字,App **不提供**任何真實輸入框。

**定位資料紅線(新增)**
- 定位僅用於地圖頁顯示玩家目前位置藍點,**單次讀取,不做背景定位、不記錄軌跡、不上傳伺服器、不持久化儲存**。
- 使用者可拒絕定位權限,App 仍可完整使用地圖與任務流程(僅不顯示藍點)。

**內容邊界**
- System Prompt 明確禁止 AI 產生投資 / 理財 / 金融產品建議。

---

## 9. 專案目錄結構(建議)

> 沿用現有 `com.example.finmaze` namespace。

```
app/src/main/java/com/example/finmaze/
├─ MainActivity.kt                # 單一 Activity,承載 Compose + Navigation
├─ FinMazeApp.kt                  # NavHost 與路由定義(新增 map/backpack 路由)
├─ ui/
│  ├─ theme/                      # 沿用專案既有 Theme
│  ├─ home/
│  │  └─ HomeScreen.kt
│  ├─ map/                        # 【新增】
│  │  ├─ MapScreen.kt             # osmdroid MapView 包裝(AndroidView)
│  │  ├─ MapViewModel.kt          # 節點狀態、定位讀取
│  │  └─ NodeMarkerRenderer.kt    # 依 NodeStatus 繪製圖標樣式
│  ├─ scenario/
│  │  └─ ScenarioScreen.kt        # 依 nodeId 動態載入 §6 情境
│  ├─ card/
│  │  ├─ KnowledgeCardScreen.kt
│  │  └─ KnowledgeCardViewModel.kt
│  ├─ backpack/                   # 【新增】
│  │  └─ BackpackScreen.kt        # 已收錄知識卡的卡片網格
│  └─ report/
│     └─ ReportScreen.kt          # 簡易條列 3 筆節點結果
├─ domain/
│  ├─ model/
│  │  ├─ UserProfile.kt           # AgeGroup, FinanceLevel 列舉
│  │  ├─ RiskLevel.kt             # HIGH / MEDIUM / SAFE
│  │  ├─ RiskExplanation.kt       # 新增 scenarioId 欄位
│  │  ├─ MissionNode.kt           # 【新增】節點資料模型(§4.1)
│  │  └─ NodeStatus.kt            # 【新增】LOCKED / UNLOCKED / COMPLETED
│  ├─ RiskExplanationService.kt   # 介面(§7.1)
│  ├─ MissionNodeRepository.kt    # 【新增】提供 3 個節點的固定座標與順序(§4.2)
│  └─ ScenarioContent.kt          # 3 個節點的固定劇情文字、選項、風險映射與兜底文案(§6)
├─ data/
│  ├─ remote/
│  │  ├─ BlueLmApi.kt             # Retrofit interface
│  │  ├─ dto/                     # ChatRequest / ChatResponse DTO
│  │  ├─ AuthInterceptor.kt       # 附加 Authorization + request_id
│  │  └─ NetworkModule.kt         # OkHttp / Retrofit 建構
│  ├─ location/                   # 【新增】
│  │  └─ PlayerLocationProvider.kt # 包裝 FusedLocationProviderClient,單次讀取
│  └─ BlueLmRiskExplanationService.kt   # 介面實作 + 錯誤映射(§7.5)
└─ state/
   └─ SessionState.kt             # 記憶體內共享狀態(profile / 節點狀態 / 決策 / 背包)
```

> 若不引入 DI 框架(MVP 可不引入),`NetworkModule`、`MissionNodeRepository` 以簡單 factory / lazy 提供實例即可。

---

## 10. 開發順序(分步驟)

每步都附「驗證方式」,可獨立確認後再進下一步。

1. **建置設定** → 驗證:`build.gradle.kts` 加入 Retrofit/OkHttp/序列化/**osmdroid**/Play Services Location 依賴、`minSdk=26`、`buildConfig=true`、`BLUELM_APP_KEY` 由 local.properties 注入、`AndroidManifest.xml` 加入定位權限;專案可編譯。
2. **領域模型與固定內容** → 驗證:`UserProfile`、`RiskLevel`、`RiskExplanation`、`MissionNode`、`NodeStatus`、`ScenarioContent`(3 節點的選項→風險映射與兜底文案)完成,單元測試可讀取。
3. **共享狀態 + Navigation 骨架** → 驗證:`home→map→scenario/{id}→card/{id}→map(迴圈3次)→report` 可依路由跳轉,狀態能傳遞,`backpack` 可從 map/report 進入。
4. **首頁 UI** → 驗證:可選畫像,首頁無任何個資欄位。
5. **地圖頁(osmdroid 整合)** → 驗證:底圖正確顯示逢甲大學校園範圍、3 個節點圖標依 `NodeStatus` 顯示對應樣式、請求定位權限後藍點正確顯示(或拒絕權限時不顯示但不崩潰)、點擊「可進入」節點正確導航,點擊「LOCKED」節點有提示且不導航。
6. **劇情頁 UI** → 驗證:依 `nodeId` 正確載入 §6 對應情境文字與 3 選項,選擇後正確記錄並導向對應知識卡頁。
7. **網路層(RiskExplanationService 實作)** → 驗證:能依 `scenarioId`+`optionId`+`profile` 成功呼叫 BlueLM 取得 `content` 並解析出解說/建議;錯誤碼能映射為 `BlueLmException`。
8. **知識卡頁三態串接** → 驗證:Loading/Success/Error 皆正確呈現;完成後正確寫入背包;斷網或塞入假錯誤時顯示對應文案、可重試、可套該節點兜底文案繼續;第 3 節點完成時額外顯示「查看素養報告」按鈕。
9. **背包頁** → 驗證:已完成節點顯示對應知識卡卡片,未完成節點顯示灰階佔位卡片,點擊可展開詳情。
10. **報告頁 + 重新開始** → 驗證:簡易條列 3 筆節點結果正確顯示,免責聲明出現;重新開始清空狀態、地圖節點重新鎖定回首頁。
11. **合規與收尾檢查** → 驗證:免責聲明出現於卡頁與報告頁;無個資欄位;定位僅單次讀取無持久化;金鑰未進版控;整條迴圈(含 3 節點)端到端跑通。

---

## 11. 完成定義(Definition of Done)

MVP v2 視為完成,當且僅當以下全部成立:

- [ ] 可在 minSdk 26 真機(vivo 裝置)安裝並啟動,單一 Activity + Compose Navigation。
- [ ] 完整走通:首頁(填畫像)→ 地圖頁(定位+3節點)→ 依序完成 3 個節點(各自:情境選擇 → AI 知識卡)→ 報告頁 → 重新開始。
- [ ] 地圖頁使用 osmdroid 正確顯示逢甲大學校園底圖與 3 個節點圖標,節點狀態(鎖定/可進入/已完成)視覺區分正確。
- [ ] 定位權限流程正確(同意顯示藍點;拒絕不阻斷主流程)。
- [ ] 3 個節點皆能成功呼叫 BlueLM(`Doubao-Seed-2.0-pro`),顯示 AI 生成的風險解說 + 一句學習建議。
- [ ] 風險等級由各節點選項固定映射正確顯示(高 / 中 / 正確示範)。
- [ ] 網路失敗 / 限流(30001)/ 當日用量(2003)/ 內容攔截(1007)皆有明確提示與重試,**不 crash**;並可用各節點兜底文案繼續完成流程。
- [ ] 背包頁能正確顯示已收錄的知識卡與未收集佔位卡片。
- [ ] 素養報告頁以簡易條列呈現 3 筆節點結果,免責聲明出現在知識卡頁與報告頁。
- [ ] 首頁無任何身分證/銀行/姓名/電話等個資欄位,只有年齡段與金融知識水平兩個列舉單選。
- [ ] AppKey 僅存於 `local.properties`,經 `BuildConfig` 讀取,程式碼與版控中無明文金鑰;osmdroid 不需金鑰。
- [ ] 定位資料僅單次讀取顯示,不記錄軌跡、不持久化、不上傳伺服器。
- [ ] 未實作任何 §12 Non-Goals 清單中的功能。

---

## 12. 明確不做(Non-Goals)

本 MVP v2 **不得**實作以下項目(不主動擴大範圍):

- **距離門檻到站判定**(玩家需實際走到節點附近才能進入任務)——本版僅做視覺點擊判定,此為 stretch goal。
- 藍心小 V 語音入口 / 語音辨識。
- 3 個節點以外的其他關卡、分支劇情樹(每節點僅單一固定路徑)。
- 由 AI 自由生成劇情本身(AI 僅生成解說與建議)。
- 真正的多人隊伍功能(頂部隊伍列僅裝飾性顯示,不可編輯、不連線)。
- 真正的代幣/貨幣兌換機制(進度顯示僅裝飾性,無兌換或商店功能)。
- 帳號登入 / 註冊。
- 雲端同步 / 後端伺服器 / 資料庫持久化。
- 背景定位、定位軌跡記錄、定位資料上傳。
- 商業模式相關功能(付費、會員、廣告等)。

---

## 13. 記憶體內狀態模型(參考)

```kotlin
data class SessionState(
    val profile: UserProfile? = null,                       // 首頁填入
    val nodes: List<MissionNodeState> = defaultNodes(),      // 3 節點的即時狀態
    val decisions: Map<String, String> = emptyMap(),         // nodeId -> selectedOptionId
    val explanations: Map<String, RiskExplanation> = emptyMap(), // nodeId -> AI結果(或兜底),即背包內容
    val currentNodeId: String? = null                        // 目前正在進行的節點
)

data class MissionNodeState(
    val node: MissionNode,      // 靜態資料(§4.1)
    val status: NodeStatus      // 動態狀態:LOCKED / UNLOCKED / COMPLETED
)
```

- 生命週期:單次 App 執行;「重新開始」時全部重置為初始值(`nodes` 重置為節點1 `UNLOCKED`、其餘 `LOCKED`,`decisions`/`explanations` 清空)。
- 不落地、不持久化。
- `explanations` 即為背包頁(§5.5)的資料來源,無需另外建立背包專屬的儲存結構。

---

## 附錄:與 v0.1 SPEC.md 的相容性說明

- BlueLM API 串接方式(端點、Header、請求/回應格式、錯誤碼對應、重試策略、金鑰管理)**完全沿用 v0.1**,僅將呼叫時機從「單一情境」擴展為「依 `scenarioId` 參數化,供 3 節點共用同一服務實例」。
- 若後續需要回退到單節點版本進行除錯,可將 `MissionNodeRepository` 暫時只回傳節點 1,不影響其餘架構。
