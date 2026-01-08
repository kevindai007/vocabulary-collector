PRD：Vocabulary Collector（Chrome Extension + Cloud Sync）v1 Final（Google Login + Azure Translate）
I. 核心问题与价值 (Problem & Value)

问题陈述（1句话）
英语学习者在 Chrome 浏览英文网页时保存生词后，无法在多端同步与持续复习，导致词库碎片化、复习链路中断。

核心目标（唯一、可衡量）
同一 Google 账号在两台设备登录后，任一端新增/编辑/删除词条在 10 秒内完成跨端可见，且词条关键字段完整率 100%（word、translation、context、url、added_at）。

II. 范围与交付物 (Scope & Deliverables)
1) 功能清单（本次交付 5 个核心功能点）

Google 登录（唯一登录方式）

扩展内点击“Sign in with Google”完成授权登录；不提供账号注册/密码登录入口。

划词查词浮层 + 一键保存

双击/划选触发浮层：展示 word、translation（中文）、可选 definition（英文）、保存按钮。

结构化采集 + 本地离线缓存

保存字段：word、translation、context（句子级）、url、page_title、added_at、times_seen、last_seen、tags、note、updated_at、sync_status。

断网仍可保存/编辑/删除（进入 outbox 队列）。

云端同步（核心交付）

新增/编辑/删除实时上传；其他设备自动拉取；离线队列重放；冲突按规则处理。

词库管理页（Dashboard）+ 导出

列表、搜索、标签、编辑笔记、删除、排序（added_at / times_seen / last_seen）。

一键导出 CSV/JSON（辅助能力）。

2) Non-Goals

不做 iOS/Android 原生 App。

不做 PDF/YouTube 等特殊场景采集。

不做复杂 SRS 算法与完整学习系统。

3) 设计稿链接

Figma：TBD-FIGMA-LINK

III. 关键流程 (Key Flow)
关键路径（A → Z）

用户安装扩展 → 点击扩展图标 → 点击 Sign in with Google。

扩展通过 Chrome Identity API 发起交互式授权（必须由用户点击触发）。
Chrome for Developers

服务端校验 Google 令牌，创建/更新用户（以 Google sub 作为主键）。
Google for Developers

用户在英文网页划词/双击 → 浮层显示翻译 → 点击保存。

扩展写本地并上传 → 服务端落库 → 标记 synced。

设备 B 登录同一 Google 账号 → 增量拉取 → 10 秒内出现新增词条。

IV. 关键规则与依赖 (Rules & Dependencies)
1) 核心规则（硬约束）

Google 身份规则（无自建账号）

用户唯一标识使用 Google ID Token 的 sub，禁止使用 email 作为主键。
Google for Developers

服务端必须校验 ID Token：aud/iss/exp 校验通过才允许访问。
Google for Developers

唯一键与去重

唯一键：(user_sub, normalized_word, language_pair)

normalized_word：trim + lower + 合并连续空格。
↳

重复保存不新增：更新 times_seen += 1、last_seen = now、updated_at = now。
↳

上下文采集规则

context 为包含该词的句子级片段；最大 240 字符；超出截断。

禁止采集/上传 input/textarea/password 等可输入区域内容。

同步一致性规则

服务端为最终真相；客户端 outbox 离线队列按时间顺序重放。

冲突：以 updated_at 更新更晚者覆盖更早者。

导出规则（CSV）

Header 固定：word,translation,context,url,page_title,added_at,times_seen,last_seen,tags,note,updated_at

安全规则（必须执行）

OAuth 客户端凭据与 Azure 翻译 Key 仅存服务端（Secret Manager）；禁止硬编码与提交仓库。
Google for Developers

Token 与用户数据仅 HTTPS 传输；服务端提供删除用户全部数据接口。

2) 技术依赖（必须落地）

客户端（Chrome Extension, Manifest V3）

OAuth：使用 Chrome Identity API 完成 OAuth2（扩展无法依赖常规 HTTPS 重定向/写 Cookie，因此依赖该 API）。
Chrome for Developers
+1

使用 getRedirectURL() 生成 https://<app-id>.chromiumapp.org/* 回跳地址；授权流程使用 launchWebAuthFlow()。
Chrome for Developers

交互式授权仅能由用户操作触发（禁止安装后/启动时自动弹窗）。
Chrome for Developers

后端（最小系统）

认证：接收 Google ID Token（HTTPS POST），服务端验证后签发本系统 session token（JWT）。

Google ID Token 验证：使用官方库校验（Java 可用 GoogleIdTokenVerifier）。
Google for Developers

数据库：PostgreSQL（users、vocab_items）+ 索引覆盖 user_sub + normalized_word、user_sub + updated_at。

缓存/限流：Redis（翻译缓存、按 user_sub 限流计数）。

API（路径固定）

POST /auth/google（提交 id_token → 返回 app_jwt + user_profile）

POST /v1/vocab

PATCH /v1/vocab/{id}

DELETE /v1/vocab/{id}

GET /v1/vocab?since=timestamp

POST /v1/vocab/batch

翻译服务（锁定选型）

Provider：Azure AI Translator
↳

Key/Endpoint 仅服务端持有；扩展不直连第三方翻译。

缓存：sha256(normalized_word + context_hash + target_lang)，TTL=30 天。


---------------

PRD: Vocabulary Collector - Dashboard & Word Card (v2)
I. 核心问题与价值 (Problem & Value)
1. 问题陈述
用户在完成 V1 阶段的“采集”后，面临大量生词堆积（Data Hoarding）却无法进行有效回顾与宏观管理，且缺乏将数据通过标准格式导出至外部工具（如 Anki/Excel）的路径，导致学习闭环断裂。

2. 核心目标
建立一个可视化的单词管理驾驶舱（Dashboard）以提供学习反馈，并提供基于语境的沉浸式复习工具（Word Card），实现“采集-管理-复习-导出”的全链路闭环。

II. 范围与交付物 (Scope & Deliverables)
1. 功能清单 (Core Features)
A. 智能仪表盘 (Smart Dashboard)
学习数据可视化：

顶部展示 3 个关键指标：Total Words (总词数), Learned Today (今日复习数), Mastery Rate (根据查看次数计算的熟练度)。

来源分布图 (Source Chart)： 基于 url 域名解析，以环形图展示单词来源（如 40% Github, 30% Medium），帮助用户认知阅读习惯。

热力图 (Activity Heatmap)： 展示近 365 天的采集/复习活跃度（类似 Github Contributions）。

高级数据管理表格：

支持多字段排序：按 added_at (默认降序), times_seen (升序优先复习生词), domain。

全文检索：同时检索 word, translation, 和 context 内容。

批量操作： 多选后支持 Batch Delete（批量删除）和 Batch Export（批量导出）。

无锁死导出 (Freedom of Data)：

提供 Export to CSV 功能。CSV 必须包含字段：word, translation, context (完整句子), source_url, tags, added_at。

CSV 文件必须采用 UTF-8 with BOM 编码，确保 Excel 打开不乱码。

B. 沉浸式单词卡 (Word Card) - 对应截图 1 & 2
三种复习模式 (Mode Switching)：

Default (英->中)： 正面显示单词；背面显示翻译 + 高亮单词的完整 Context 句子 + 来源链接。

Reverse (中/句->英)： 正面显示翻译 + 挖空/遮盖单词的 Context 句子；背面揭晓英文原词。

Random (随机)： 对当前选中列表（或全量列表）进行 Fisher-Yates 乱序排列。

沉浸式交互：

全屏遮罩层（Overlay），隐藏侧边栏。

键盘快捷键支持：Space (翻转), → (下一个), ← (上一个)。

TTS 发音：点击喇叭图标调用浏览器 speechSynthesis 朗读单词。

2. Non-Goals (本次不做)
不做复杂的 SRS 算法： 本次不实现 SuperMemo/Anki 的 SM-2 记忆曲线算法，仅支持线性或随机遍历。

不做社交分享： 不做“打卡分享到朋友圈”或排行榜功能。

不做多词书： 仅支持默认的一个 Default 词书，不支持创建多个文件夹分类。

3. 设计稿链接
Figma: [TBD-Link-To-Dashboard-WordCard-UI] (待 UI 补充)

III. 关键流程 (Key Flow)
1. 关键路径 (Critical Paths)
路径 A：从宏观分析到精准复习

用户进入 Dashboard 页。

查看 Source Chart，发现自己在 "nytimes.com" 采集的词很多。

在搜索框/过滤器中输入 "nytimes"，列表筛选出相关单词。

点击列表上方的 "Start Word Card" 按钮。

系统仅加载筛选出的单词进入 Word Card 模式。

路径 B：全量复习与数据导出

用户点击左侧 Word Card 菜单。

默认加载全量单词，进入 Default 模式。

用户按下 Space 翻转卡片，查看 Context 句子确认语境。

用户点击右下角 Upgrade/Export (对应需求中的导出)。

浏览器下载 vocabulary_backup_YYYYMMDD.csv。

IV. 关键规则与依赖 (Rules & Dependencies)
1. 核心规则 (Core Rules)
状态同步规则：

在 Word Card 中每完成一次翻转（Flip），本地 times_seen 计数器 +1。

退出 Word Card 模式时，触发一次 PATCH /v1/vocab/batch 同步请求，更新云端统计数据。

Context 高亮与挖空规则 (Regex)：

Default 模式： 使用正则 new RegExp(word, 'gi') 匹配 Context 中的单词，并包裹 <b> 标签进行高亮。

Reverse 模式： 必须将 Context 中的单词替换为 _______ (下划线)，防止答案泄露，同时保留首尾标点。

变形词处理： 若精确匹配失败（如 saved vs save），则仅展示原始句子，不强制高亮，避免错误匹配。

排序与过滤规则：

Dashboard 的默认排序为 added_at DESC（最新采集在最前）。

Dashboard 分页每页展示 20 条，前端实现分页（假定总词量 < 5000，全量加载前端分页体验更佳）。

2. 技术依赖 (Tech Dependencies)
图表库： 使用轻量级 Chart.js 或 Recharts 实现 Dashboard 的环形图和热力图。

语音能力： 依赖 window.speechSynthesis API，不调用第三方收费 TTS API。

CSV 生成： 前端直接生成 Blob 对象下载，不消耗后端计算资源。

V. 验收标准与待决 (Acceptance & TBD)
1. 验收标准 (Acceptance Criteria)
AC1 (Dashboard): 登录后 Dashboard 能在 1 秒内渲染出 Top Row 统计数据和 Source Chart，且数据与列表总数一致。

AC2 (Filters): 在搜索框输入单词或句子片段，列表能实时（<200ms）过滤出匹配项。

AC3 (Reverse Mode): 进入 Reverse 模式，卡片正面显示的 Context 句子中，目标单词必须被隐藏，且点击翻转后能看到正确原词。

AC4 (Export): 点击导出生成的 CSV 文件，使用 Microsoft Excel 打开时，中文翻译和 Context 句子显示正常（无乱码），且包含来源 URL。

AC5 (Keyboard): 在 Word Card 界面，仅使用键盘（空格、左右方向键）能完成完整的复习流程，无焦点丢失问题。

2. TBD (待决事项)
Q1: 当 Context 句子过长（超过 200 字符）导致卡片显示溢出时，如何处理？

建议方案： 使用 CSS line-clamp: 4 进行截断，鼠标 Hover 时显示全文。（需 Designer 确认） -> Owner: Designer

Q2: Reverse 模式下，如果同一个 Context 里出现两次目标单词，正则替换是否全部替换？

建议方案： 是，全部替换为下划线。 -> Owner: Dev

Q3: 移动端浏览器打开 Dashboard 时的适配方案？

当前结论： V2 版本暂不支持移动端响应式，若屏幕宽度 < 1024px，显示“请使用桌面端访问”提示。 -> Owner: PM