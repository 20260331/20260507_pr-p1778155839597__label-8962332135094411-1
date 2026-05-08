# 完善试卷时长限制功能

> **Workspace:** d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2

---

## User
完善试卷上的时长限制功能，开始考试记录截止时间，超时自动提交答卷。沿用现有 Spring Boot 分层架构，不新增定时任务依赖。

## Assistant
### Relevant Code Snippets
1. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\entity\ExamRecord.java:L1-L50
  — 该文件定义了考试记录实体类，包含考试相关的基本属性和方法。
2. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\entity\Paper.java:L1-L50
  — 该文件定义了试卷实体类，包含试卷的基本属性和方法。
3. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\controller\ExamController.java:L1-L50
  — 该文件是考试相关的控制器，处理考试相关的HTTP请求。
4. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\controller\PaperController.java:L1-L50
  — 该文件是试卷相关的控制器，处理试卷相关的HTTP请求。
5. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\service\ExamService.java:L1-L50
  — 该文件是考试服务层，包含考试业务逻辑的实现。
6. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\service\PaperService.java:L1-L50
  — 该文件是试卷服务层，包含试卷业务逻辑的实现。
7. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\mapper\ExamRecordMapper.java:L1-L50
  — 该文件定义了考试记录的数据访问接口，用于数据库操作。
8. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\mapper\PaperMapper.java:L1-L50
  — 该文件定义了试卷的数据访问接口，用于数据库操作。
9. d:\code\trae\gsb\20260507_pr\label-01258-main-feature迭代-1\TestM_2\backend\src\main\java\com\exam\dto\SubmitExamRequest.java:L1-L30
  — 该文件定义了提交考试请求的数据传输对象。

现在让我添加 `checkAndHandleTimeout` 方法并更新 `submitExam` 方法，使其也能处理超时提交：

现在更新 `submitExam` 以处理超时状态并添加超时检查：

现在更新 `loadExamRecord` 以包含 `durationMinutes`：

现在更新前端。首先，添加用于检查超时的API，然后更新 ExamTake.vue 以使用服务器返回的 `deadline`：

现在，我将更新 ExamTake.vue，使其使用服务器端返回的截止时间并添加轮询功能：

现在更新计时器和数据加载逻辑：

现在替换 `loadData` 函数以使用服务器返回的截止时间：

现在，在 `startTimer` 函数之后添加 `startPolling` 函数，并更新 `startTimer` 中的超时处理逻辑：

现在更新 `handleSubmit` 以支持自动提交（跳过确认对话框）：

现在更新 `onUnmounted`，使其也清除 `pollTimer`：

现在我还要检查是否存在可能需要处理 `TIMEOUT` 状态的其他前端视图：

好的，只有一个引用。让我再检查一下可能显示考试状态的 `ScoreList` 和 `ScoreDetail` 视图：

`ScoreList` 和 `ScoreDetail` 视图不直接按状态过滤，所以不需要为了 `TIMEOUT` 而修改。现在我来验证所有修改文件的最终状态：

现在让我来检查一下 `ScoreService` 是否查询 `exam_record` 表，并且是否需要处理 `TIMEOUT` 状态：

重要提示：`ScoreService.getMyScores()` 会按 `status = "SUBMITTED"` 进行过滤，因此 `TIMEOUT` 状态的记录不会显示在成绩列表中。我需要更新此查询以包含超时记录：

还需要更新排名查询：

现在我来检查 `GradingService` 是否也需要更新：

`GradingService.getPendingList()` 也按 `status = "SUBMITTED"` 过滤，需要包含 `TIMEOUT`：

现在我来处理一个 SQLite 特性：由于使用了 `CREATE TABLE IF NOT EXISTS`，现有的数据库将不会有 `deadline` 列。我需要添加一条 ALTER TABLE 语句，或者依赖 `DatabaseInitializer` 来优雅地处理它。让我检查一下 `DatabaseInitializer` 是如何处理失败的语句的：

现在让我更新 ScoreList.vue，使其也能显示 TIMEOUT 状态标签，这样用户就可以区分提交和超时：

所有修改已完成。下面是完整的改动总结：

---

## 时长限制功能实现总结

### 设计思路

采用 **"开始时记录截止时间 + 惰性超时检查"** 的方案，无需新增定时任务依赖：

1. **开始考试时**计算并持久化 `deadline`（= 开始时间 + 试卷时长）
2. **每次访问考试记录时**（查询/提交/轮询），惰性检查是否超时，超时则自动提交
3. **前端**基于服务端返回的 `deadline` 精确倒计时，超时自动提交；同时每 30 秒轮询服务端，防止客户端时钟不准

### 修改的文件

#### 后端

| 文件 | 改动 |
|---|---|
| `ExamRecord.java:20` | 新增 `deadline` 字段（持久化）、`durationMinutes`（非持久化，前端用）、状态新增 `TIMEOUT` |
| `schema.sql:60,93-94` | `exam_record` 表新增 `deadline` 列；`ALTER TABLE` 为已有数据库兼容 |
| `ExamService.java:57-58` | `startExam()` 中计算 `deadline = now + durationMinutes` 并持久化 |
| `ExamService.java:109-121` | 新增 `checkAndHandleTimeout()` 私有方法：若 `IN_PROGRESS` 且当前时间超过 `deadline`，标记为 `TIMEOUT` 并自动阅客观题 |
| `ExamService.java:98-107` | 新增 `checkTimeout()` 公有方法：供前端轮询接口调用 |
| `ExamService.java:86-96` | `getExamRecord()` 中加入 `checkAndHandleTimeout()` 惰性检查 |
| `ExamService.java:132-139` | `submitExam()` 中加入超时检查，提交时若已超时则拒绝并提示 |
| `ExamService.java:207` | `loadExamRecord()` 返回 `durationMinutes` 给前端 |
| `ExamController.java:42-46` | 新增 `GET /api/exam/check-timeout/{id}` 接口 |
| `ScoreService.java:30` | `getMyScores()` 查询条件 `status IN ('SUBMITTED','TIMEOUT')` |
| `ScoreService.java:84` | `getRanking()` 同上兼容 `TIMEOUT` 状态 |
| `GradingService.java:32` | `getPendingList()` 同上兼容 `TIMEOUT` 状态 |

#### 前端

| 文件 | 改动 |
|---|---|
| `api/index.js:29` | 新增 `checkExamTimeout` API |
| `ExamTake.vue:113` | 引入 `checkExamTimeout` |
| `ExamTake.vue:186-189` | 使用服务端返回的 `deadline` 精确计算剩余时间（替换原来的硬编码 120 分钟） |
| `ExamTake.vue:198-207` | `startTimer()` 超时时调用 `handleSubmit(true)` 跳过确认 |
| `ExamTake.vue:210-223` | 新增 `startPolling()`：每 30 秒轮询服务端检查超时，服务端返回超时则自动跳转 |
| `ExamTake.vue:250-285` | `handleSubmit(isAutoSubmit)` 支持自动提交模式（跳过确认弹窗）和服务端超时响应处理 |
| `ScoreList.vue:22-28` | 新增"提交方式"列，区分"正常提交"与"超时提交" |

### 超时自动提交流程

```
用户开始考试 → 服务端记录 deadline → 前端基于 deadline 倒计时
    ↓ (时间到)
前端: handleSubmit(true) 自动提交（无确认弹窗）
    ↓ (同时)
服务端: checkAndHandleTimeout() 惰性检查
    → 标记 status=TIMEOUT, submitTime=now
    → 执行 autoGradeObjective() 自动阅客观题
    ↓
成绩/批改/排行榜 均兼容 TIMEOUT 状态
```

## User
保证时间一到就把学生当时已经写下的答案保存后再交卷，再把超时后的提示和成绩页改成一眼能看清这次是自动提交、哪些答案已经算进去了。

## Assistant
先读取当前所有需要改动的文件的最新内容：

现在，最重要的改变是——重写 ExamTake.vue，以添加自动保存、先保存后提交、轮询时也进行保存、以及保存状态指示器：

现在添加 `autoSaveTimer`、`lastSaveTime` 以及自动保存逻辑：

现在，请添加 `buildAnswerPayload` 辅助函数和 `doSaveAnswers` 函数，然后更新 `loadData`、`startTimer`、`startPolling`、`handleSubmit` 和 `onUnmounted`：

现在更新 `loadData` 以启动自动保存计时器：

现在，更新 `startTimer` 以便先保存再提交，并更新 `startPolling` 以便在检测到超时时也进行保存：

现在更新 `handleSubmit`，使其在自动提交时始终先保存，并更新 `onUnmounted`：

现在，将自动保存状态指示器添加到头部栏：

现在为自动保存状态指示器添加 CSS：

现在重写 `ScoreList.vue`，以便更清晰地显示超时情况，并统计已答/未答题目。我需要先检查后端在成绩详情中是否返回了答案列表——它确实返回了。对于分数列表，我们需要添加已答/未答的摘要。最简单的方法是：后端已经返回了带有答案的成绩列表，所以我可以在前端计算它。让我检查 `getMyScores` 返回了什么：

查看 `ScoreService.getMyScores()`，它只设置了 `paperTitle` 但没有加载答案。为了避免额外的后端更改，我将给 `ExamRecord` 添加一个简单的 `answeredCount` 字段。实际上，更好的方法是：在 `ScoreService.getMyScores()` 中也加载答案并计算已答数量。我来添加一个非持久化的 `answeredCount` 字段。

现在更新 `ScoreService.getMyScores()` 来填充这些统计信息：

现在更新 `ScoreList.vue`，以便更清晰地显示超时信息：

现在，添加 `rowClassName` 函数，并更新脚本/样式：

现在更新样式：

现在重写 `ScoreDetail.vue`，以添加超时横幅和每道题的作答/未作答徽章：

现在更新问题卡头部，以显示已作答/未作答的徽章：

现在，为超时横幅和卡片添加 CSS：

现在我需要确保 `WarningFilled` 图标在 ScoreDetail.vue 中被导入。Element Plus 图标通常通过全局注册使用，但让我检查一下 ExamTake.vue 是如何处理图标导入的——它似乎直接使用组件名称而没有显式导入。Element Plus 图标通过 `<el-icon>` 自动注册。然而，`WarningFilled` 需要全局注册或显式导入。让我检查一下项目是如何注册图标的：

好的，所有 Element Plus 图标都已全局注册。`WarningFilled`、`Loading`、`CircleCheck` 都可用。现在让我最后验证一下关键文件，以确保一切保持一致：

所有改动完成。以下是这次迭代的完整总结：

---

## 本次改动总结

### 核心诉求

1. **超时前先保存答案再提交** — 确保学生已写的答案不丢失
2. **超时后的提示和成绩页一目了然** — 让学生看清这次是自动提交、哪些答案已算进去

### 改动文件清单

#### 后端 — 新增自动保存接口

| 文件 | 改动 |
|---|---|
| `ExamRecord.java:37-41` | 新增 `answeredCount`、`totalQuestionCount` 非持久化字段 |
| `ExamService.java:123-150` | 新增 `saveAnswers()` 方法：只写入答案、不改变考试状态，幂等安全 |
| `ExamController.java:48-52` | 新增 `POST /api/exam/save-answers` 接口 |
| `ScoreService.java:39-46` | `getMyScores()` 查询时统计每条记录的 `answeredCount`/`totalQuestionCount` |

#### 前端 — 自动保存 + 醒目展示

| 文件 | 改动 |
|---|---|
| `api/index.js:30` | 新增 `saveExamAnswers` API |
| **ExamTake.vue** | |
| — 脚本 | 新增 `doSaveAnswers()`、`buildAnswerPayload()` 辅助函数 |
| — 脚本 | 新增 `autoSaveTimer` 每 30 秒调用 `saveExamAnswers` |
| — 脚本 | `startTimer()` 超时时**先 `doSaveAnswers()` 再 `handleSubmit(true)`**，保证答案落库后再提交 |
| — 脚本 | `startPolling()` 检测到服务端超时后也先停自动保存（答案已由前次自动保存写入） |
| — 模板 | 顶栏新增自动保存状态指示器（旋转 loading / 绿色"已自动保存"） |
| — 样式 | `.auto-save-status` 相关样式 |
| **ScoreList.vue** | |
| — 模板 | 提交方式列改为深色 `effect="dark"` 标签 + "已答 X / Y 题"统计文字 |
| — 模板 | 超时行整行浅红背景（`:row-class-name` + `:deep(.timeout-row)`） |
| — 脚本 | 新增 `rowClassName` 函数 |
| **ScoreDetail.vue** | |
| — 模板 | 顶部新增红色超时横幅（⚠ 图标 + "超时自动提交"标题 + 说明文字） |
| — 模板 | summary-card 超时时改为红色渐变 + 标签 |
| — 模板 | 每题 header 超时记录显示绿色"已作答" / 灰色"未作答"标签 |
| — 样式 | `.timeout-banner`、`.timeout-card` 样式 |

### 超时自动提交的完整数据流

```
考试中每 30 秒 → saveExamAnswers() → 答案写入 DB（只存不改状态）
   ↓ (倒计时归零)
doSaveAnswers() → 最后一笔答案写入 DB
   ↓ (确认落库后)
handleSubmit(true) → submitExam() → 服务端存答案+改状态+自动阅客观题
   ↓ (若前端来不及提交)
服务端 checkAndHandleTimeout() → 惰性检查 deadline → 标记 TIMEOUT + 自动阅客观题
                               （前端自动保存的答案已在 DB 中，一并纳入评分）
```

成绩页展示效果：
- **ScoreList**：超时行整行浅红背景 + 深红色"超时自动提交"标签 + "已答 3 / 5 题"
- **ScoreDetail**：顶部红色横幅说明"系统自动提交了已保存的答案" + 每题标注"已作答"/"未作答"

## User
把超时那一刻的答案保存和自动交卷放到服务端一次做完，再把成绩详情改准确，让学生回来看时能直接看懂这次自动提交到底算进去了哪些答案

## Assistant
在 `ExamService` 中，用 `timeoutSubmit()` 替换 `checkAndHandleTimeout` + `saveAnswers` 两步逻辑。这个新方法一次事务完成：**接收前端传来的答案 → 写入 DB → 标记 TIMEOUT → 自动阅客观题**。

现在重写 ExamTake.vue：将 `saveExamAnswers` 替换为 `timeoutSubmitExam`，将超时流程简化为一步，并将自动保存改为通过 `submitExam` 来实现（它已经会保存答案了）：

现在替换 `doSaveAnswers` 和 `buildAnswerPayload`，然后简化计时器/提交逻辑：

等等，对 `submitExam` 的自动保存调用实际上会提交考试——这不对。自动保存应该只保存答案，而不改变状态。但我移除了 `saveAnswers` 端点。让我重新考虑一下...

正确的方法是：保留 `saveAnswers` 后端方法和端点用于周期性自动保存，但对于超时提交，则使用新的 `timeoutSubmit`。让我恢复后端的 `saveAnswers` 和端点，并在前端也将它们重新添加回来。

我需要把 `saveAnswers` 添加回服务中。让我把它加回 `timeoutSubmit` 之后：

也要把 `save-answers` 端点重新添加回控制器：

现在，恢复前端的 `saveExamAnswers` API，并修复 `ExamTake.vue`：

现在修复 ExamTake.vue：更新导入和 `doAutoSave` 以使用 `saveExamAnswers`，并修复超时处理器以使用 `timeoutSubmitExam`：

现在修复 `doAutoSave` 回到使用 `saveExamAnswers`:

现在更新 `startTimer`，使其直接使用 `timeoutSubmitExam` (一步操作)，而不是之前的保存后提交流程：

修复 `startAutoSave` 以使用 `doAutoSave`:

现在更新 `handleSubmit` — 移除 `isAutoSubmit` 参数，因为它不再用于超时（现在 `handleTimeoutSubmit` 负责处理）。

现在，请彻底重写 `ScoreDetail.vue`，提供清晰的作答/未作答区分、摘要统计条，并改进超时页面的用户体验：

所有改动完成。以下是本次迭代的完整总结：

---

## 改动总结

### 核心变化：超时保存+交卷合并为服务端单次事务

之前的流程是前端分两步做（先 `saveExamAnswers` 再 `submitExam`），如果两步之间网络断了答案就丢了。现在改为：

**前端倒计时归零 → 一次调用 `POST /api/exam/timeout-submit` → 服务端一个事务内完成：写入答案 + 标记 TIMEOUT + 自动阅客观题**

### 修改文件清单

#### 后端

| 文件 | 改动 |
|---|---|
| `ExamService.java:123-159` | 新增 `timeoutSubmit(SubmitExamRequest)`：一次 `@Transactional` 内 ①接收前端传来的答案写入 DB ②标记 `status=TIMEOUT` ③调用 `autoGradeObjective()` 自动阅客观题 |
| `ExamService.java:109-121` | `checkAndHandleTimeout()` 改为仅作为惰性兜底（轮询/刷新时发现已超时，用 DB 中已有答案自动提交，不接收新答案） |
| `ExamController.java:48-52` | 新增 `POST /api/exam/timeout-submit` 端点 |

#### 前端

| 文件 | 改动 |
|---|---|
| `api/index.js:30` | 新增 `timeoutSubmitExam` API |
| **ExamTake.vue** | |
| — `startTimer()` | 超时后直接调 `handleTimeoutSubmit()`，不再两步走 |
| — `handleTimeoutSubmit()` | **新增**：一步调用 `timeoutSubmitExam(buildAnswerPayload())`，服务端一次性完成保存+交卷+阅卷 |
| — `handleSubmit()` | 移除 `isAutoSubmit` 参数，只用于学生主动点击"提交答卷" |
| **ScoreDetail.vue** | **全面重构** |
| — 顶部横幅 | 红色左边框 + 具体数字："已作答的 **3** 题已纳入评分，未作答的 **2** 题按 0 分计" |
| — 摘要卡片 | 正常提交绿色标签 / 超时提交红色渐变+红色标签 |
| — 作答统计条 | **新增**：`已作答 3` / `未作答 2` / `总题数 5` + 红色提示"未作答题按 0 分计入成绩" |
| — 每题卡片 | 已作答题蓝色左边框 / 未作答题灰色左边框+灰底；每题标签统一显示"已作答"/"未作答" |
| — 你的答案区 | 未作答题用虚线边框 + `—` 占位 + Minus 图标，视觉上一目了然 |

### 超时提交的完整数据流

```
倒计时归零
  ↓
前端: handleTimeoutSubmit()
  ↓ 一次 HTTP 调用
POST /api/exam/timeout-submit { examRecordId, answers: [...] }
  ↓ 服务端 @Transactional 事务内
  ① 将前端传来的答案逐题写入 answer_record
  ② exam_record.status = TIMEOUT, submitTime = now
  ③ autoGradeObjective() 自动阅客观题
  ↓ 返回成功
前端: 跳转成绩页
```

**兜底路径**：如果前端来不及调用（如浏览器崩溃），服务端的 `checkAndHandleTimeout()` 惰性检查会在下次访问时用 DB 中已自动保存的答案完成超时提交。

