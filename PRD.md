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