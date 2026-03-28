# Clipping — 系统设计文档

> 版本: 1.0
> 日期: 2026-03-23

---

## 1. 系统架构

### 1.1 整体架构

系统采用前后端分离架构，主目录下包含两个独立项目：

```
clipping/
├── docs/                        # 项目文档
│   ├── requirements.md          # 需求文档
│   └── design.md                # 设计文档（本文件）
├── clipping-server/             # 后端项目（独立 Spring Boot）
└── clipping-web/                # 前端项目（独立 React）
```

### 1.2 架构图

```
┌──────────────────────────────────────────────────────────────────┐
│                    clipping-web (React + Ant Design)             │
│                                                                  │
│  ┌──────────┐ ┌────────────┐ ┌──────────┐ ┌──────┐ ┌────────┐  │
│  │Dashboard │ │ProjectEditor│ │UploadMgr │ │Accts │ │TaskMon │  │
│  └──────────┘ └────────────┘ └──────────┘ └──────┘ └────────┘  │
└───────────────────────────┬──────────────────────────────────────┘
                            │ REST API + WebSocket (STOMP)
                            │ http://localhost:8080/api
┌───────────────────────────▼──────────────────────────────────────┐
│                   clipping-server (Spring Boot 3.3)              │
│                                                                  │
│  ┌──────────────────────────────────────────────────┐           │
│  │                  Controller 层                    │           │
│  │  Project │ Video │ Task │ AI │ Upload │ Platform  │           │
│  └────────────────────────┬─────────────────────────┘           │
│                           │                                      │
│  ┌────────────────────────▼─────────────────────────┐           │
│  │                   Service 层                      │           │
│  │                                                   │           │
│  │  ┌─────────────┐ ┌──────────────┐ ┌───────────┐ │           │
│  │  │ 视频处理     │ │  AI 导演      │ │ 平台上传  │ │           │
│  │  │             │ │              │ │           │ │           │
│  │  │ · 分析      │ │ · 转录       │ │ · B站 API │ │           │
│  │  │ · 剪切      │ │ · 高光检测    │ │ · 抖音API │ │           │
│  │  │ · 字幕      │ │ · 内容生成    │ │ · 快手API │ │           │
│  │  │ · 转场      │ │ · BGM匹配    │ │ · 小红书   │ │           │
│  │  │ · 混音      │ │ · 封面选择    │ │ · 视频号   │ │           │
│  │  │ · 适配      │ │              │ │           │ │           │
│  │  └──────┬──────┘ └──────┬───────┘ └─────┬─────┘ │           │
│  └─────────┼───────────────┼───────────────┼────────┘           │
│            │               │               │                     │
│  ┌─────────▼───┐  ┌────────▼──────┐ ┌─────▼──────────┐        │
│  │ FFmpeg      │  │ OpenAI API    │ │ Platform APIs  │        │
│  │ Engine      │  │ (GPT/Whisper) │ │ + Playwright   │        │
│  │(ProcessBld) │  │ (HTTP Client) │ │ (Browser Auto) │        │
│  └─────────────┘  └───────────────┘ └────────────────┘        │
└───────────────────────────┬──────────────────────────────────────┘
          ┌─────────────────┼─────────────────┐
          ▼                 ▼                 ▼
   ┌────────────┐   ┌────────────┐   ┌──────────────┐
   │ PostgreSQL │   │   Redis    │   │ 本地文件存储  │
   │  (元数据)   │   │ (队列+缓存) │   │  (视频/音频)  │
   └────────────┘   └────────────┘   └──────────────┘
```

---

## 2. 技术栈

### 2.1 后端 (clipping-server)

| 组件 | 技术选型 | 版本 | 理由 |
|------|---------|------|------|
| 框架 | Spring Boot | 3.3.x | 成熟稳定，Java 21 支持 |
| 语言 | Java | 21 | 最新 LTS，虚拟线程支持 |
| 构建 | Maven | - | 标准依赖管理 |
| ORM | Spring Data JPA + Hibernate | - | 声明式数据访问 |
| 数据库 | PostgreSQL | 15+ | JSONB 支持灵活配置 |
| 缓存/队列 | Redis + Redisson | 3.36 | 任务队列 + 缓存，一石二鸟 |
| 数据库迁移 | Flyway | - | Schema 版本控制 |
| 视频处理 | FFmpeg CLI (ProcessBuilder) | - | 比 JavaCV 更灵活稳定，见 §4.1 |
| AI 接口 | OkHttp → OpenAI API | - | GPT-4o 内容分析 + Whisper 语音转文字 |
| 浏览器自动化 | Playwright for Java | 1.48 | 小红书/视频号上传 |
| 实时通信 | Spring WebSocket (STOMP) | - | 任务进度实时推送 |
| 工具 | Lombok, Commons IO, Gson | - | 减少样板代码 |

### 2.2 前端 (clipping-web)

| 组件 | 技术选型 | 理由 |
|------|---------|------|
| 框架 | React 18 + TypeScript | 类型安全，现代特性 |
| UI 库 | Ant Design 5.x | 组件丰富，中文友好 |
| 状态管理 | Zustand | 轻量，比 Redux 少样板 |
| 视频播放器 | video.js | 成熟稳定 |
| HTTP 客户端 | Axios | 拦截器/取消请求 |
| WebSocket | SockJS + @stomp/stompjs | 匹配后端 STOMP |
| 构建工具 | Vite | 开发服务器快 |
| 路由 | React Router v6 | 标准路由方案 |

---

## 3. 数据库设计

### 3.1 ER 关系图

```
app_user 1──N project 1──N source_video 1──N video_segment
    │              │
    │              ├── 1──N processing_task
    │              │
    │              ├── 1──N output_video ──1 bgm_track
    │              │         │
    │              │         └── 1──N upload_record
    │              │                      │
    │              └── N──1 editing_template
    │
    └── 1──N platform_account ──1──N upload_record
```

### 3.2 核心表结构

#### app_user — 用户

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| username | VARCHAR(64) UNIQUE | 用户名 |
| password_hash | VARCHAR(256) | 密码哈希 |
| email | VARCHAR(128) | 邮箱 |
| created_at | TIMESTAMP | 创建时间 |

#### project — 项目

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| user_id | BIGINT FK → app_user | 所属用户 |
| name | VARCHAR(256) | 项目名称 |
| description | TEXT | 项目描述 |
| status | VARCHAR(32) | DRAFT / PROCESSING / READY / PUBLISHED / ARCHIVED |
| template_id | BIGINT FK → editing_template | 使用的模板 |
| config | JSONB | 项目级配置覆盖 |
| created_at / updated_at | TIMESTAMP | 时间戳 |

#### source_video — 源视频

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| project_id | BIGINT FK → project | 所属项目 |
| original_name | VARCHAR(512) | 原始文件名 |
| file_path | VARCHAR(1024) | 存储相对路径 |
| file_size | BIGINT | 文件大小 (bytes) |
| duration_ms | BIGINT | 时长 (毫秒) |
| width / height | INT | 分辨率 |
| fps | DECIMAL(6,2) | 帧率 |
| codec / format | VARCHAR | 编码/格式 |
| metadata | JSONB | ffprobe 完整输出 |
| transcript | TEXT | 转录全文 |
| transcript_srt | TEXT | SRT 格式字幕 |
| status | VARCHAR(32) | UPLOADED / ANALYZING / ANALYZED / ERROR |

#### video_segment — 视频片段

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| source_video_id | BIGINT FK → source_video | 所属视频 |
| start_ms / end_ms | BIGINT | 片段起止时间 |
| segment_type | VARCHAR(32) | SCENE / HIGHLIGHT / FILLER / SILENCE |
| score | DECIMAL(4,2) | AI 评分 (0-10) |
| label | VARCHAR(256) | AI 标注 |
| transcript | TEXT | 该片段转录 |
| selected | BOOLEAN | 是否选入最终剪辑 |
| sort_order | INT | 排列顺序 |

#### processing_task — 处理任务

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| project_id | BIGINT FK → project | 所属项目 |
| task_type | VARCHAR(64) | ANALYZE / DETECT_SCENES / TRANSCRIBE / AI_PLAN / CLIP / ADD_SUBTITLES / ADD_TRANSITIONS / ADD_BGM / RENDER / ADAPT_PLATFORM / UPLOAD |
| status | VARCHAR(32) | PENDING / QUEUED / RUNNING / COMPLETED / FAILED / CANCELLED |
| priority | INT | 优先级 (默认 5) |
| progress | INT | 进度 0-100 |
| input_params | JSONB | 任务输入参数 |
| output_result | JSONB | 任务输出结果 |
| error_message | TEXT | 错误信息 |
| retry_count / max_retries | INT | 重试计数 |
| started_at / completed_at | TIMESTAMP | 执行时间 |

#### output_video — 输出视频

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| project_id | BIGINT FK → project | 所属项目 |
| platform | VARCHAR(32) | 目标平台 (NULL=母版) |
| file_path | VARCHAR(1024) | 文件路径 |
| file_size / duration_ms | BIGINT | 大小/时长 |
| width / height | INT | 分辨率 |
| title / description | VARCHAR/TEXT | 标题/描述 |
| tags | TEXT[] | 标签数组 |
| cover_path / subtitle_path | VARCHAR | 封面/字幕路径 |
| bgm_id | BIGINT FK → bgm_track | 使用的 BGM |

#### platform_account — 平台账号

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| user_id | BIGINT FK → app_user | 所属用户 |
| platform | VARCHAR(32) | DOUYIN / BILIBILI / KUAISHOU / XIAOHONGSHU / WECHAT_CHANNELS |
| account_name / account_id | VARCHAR | 账号名/平台ID |
| auth_type | VARCHAR(16) | OAUTH / COOKIE |
| access_token / refresh_token | TEXT | 加密存储 |
| token_expires_at | TIMESTAMP | Token 过期时间 |
| session_data | TEXT | 加密 Cookie JSON |
| status | VARCHAR(32) | ACTIVE / EXPIRED / NEEDS_REAUTH / BANNED |

#### upload_record — 上传记录

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| project_id / output_video_id / platform_account_id | BIGINT FK | 关联 |
| platform | VARCHAR(32) | 平台 |
| status | VARCHAR(32) | PENDING / UPLOADING / UPLOADED / PUBLISHED / UNDER_REVIEW / REJECTED / FAILED |
| platform_video_id | VARCHAR(128) | 平台侧视频ID |
| platform_url | VARCHAR(512) | 平台视频链接 |
| scheduled_at / uploaded_at / published_at | TIMESTAMP | 时间 |
| error_message | TEXT | 错误信息 |
| retry_count | INT | 重试次数 |

#### editing_template — 剪辑模板

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| user_id | BIGINT FK (nullable) | 创建者 (NULL=系统模板) |
| name | VARCHAR(128) | 模板名 |
| category | VARCHAR(64) | 分类 (VLOG/GAMING/PRODUCT...) |
| config | JSONB | 完整配置 (剪辑风格/转场/字幕/BGM等) |
| is_system | BOOLEAN | 是否系统预设 |

#### bgm_track — BGM 音乐库

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGSERIAL PK | 主键 |
| name / artist | VARCHAR | 曲名/艺术家 |
| file_path | VARCHAR(1024) | 文件路径 |
| duration_ms | BIGINT | 时长 |
| genre / mood | VARCHAR(64) | 流派/情绪 |
| tempo_bpm | INT | BPM |
| is_royalty_free | BOOLEAN | 是否免版权 |
| tags | TEXT[] | 标签 |

---

## 4. 核心模块设计

### 4.1 视频处理引擎

**选择 FFmpeg CLI (ProcessBuilder) 而非 JavaCV 的原因**：

| 对比项 | FFmpeg CLI | JavaCV |
|--------|-----------|--------|
| 复杂滤镜 | 原生支持全部 filtergraph | API 笨重，难以表达 |
| 调试 | 可复制命令终端运行 | 需要 JNI 调试 |
| 稳定性 | 进程隔离，崩溃不影响 JVM | JNI 内存泄漏风险 |
| 版本跟进 | 直接用最新 FFmpeg | 依赖 Bytedeco 发布 |

**核心类**：

```
engine/
├── FfmpegExecutor.java          # ProcessBuilder 封装
│   - executeAsync(): CompletableFuture<ProcessResult>
│   - 解析 -progress pipe:1 输出获取进度
│   - 通过 ApplicationEventPublisher 发布进度事件
│   - 可配置超时
│
├── FfmpegCommandBuilder.java    # 流式 API
│   - input(path), output(path)
│   - videoFilter(filter), audioFilter(filter)
│   - complexFilter(filtergraph)
│   - codec(video, audio), format(fmt)
│   - trim(start, end), scale(w, h)
│   - build(): List<String>
│
├── FfprobeAnalyzer.java         # 视频元数据
│   - analyze(path): VideoMetadata
│   - 调用 ffprobe -print_format json
│   - 解析分辨率/时长/帧率/编码
│
└── ProcessResult.java           # 执行结果
    - exitCode, stdout, stderr, durationMs
```

**处理流水线**：

```
UPLOAD → ANALYZE → DETECT_SCENES → AI_PLAN → CLIP
   → ADD_SUBTITLES → ADD_TRANSITIONS → ADD_BGM → RENDER → ADAPT_PLATFORMS
```

每个步骤为独立任务（processing_task），可独立重试。

### 4.2 AI 导演模块

```
service/ai/
├── AiDirectorService.java        # 编排所有 AI 功能
├── TranscriptionService.java     # Whisper API → SRT
├── ContentAnalysisService.java   # LLM 高光检测 + 标题/描述/标签生成
├── BgmMatchingService.java       # AI 情绪分析 → BGM 匹配
└── CoverSelectionService.java    # 截帧 + AI 评分选封面
```

**高光检测策略（两层）**：

1. **FFmpeg 场景检测** (快速/本地): `select='gt(scene,0.3)'` 检测画面突变
2. **LLM 内容分析** (智能/API): 将转录文本 + 场景时间戳发给 LLM，让 AI 判断最有吸引力的片段

**语音转字幕流程**：

```
视频 → FFmpeg 提取音频 (WAV 16kHz mono) → Whisper API → SRT 字幕文件
    → FFmpeg 字幕烧录 (subtitles filter, Microsoft YaHei 字体)
```

### 4.3 平台上传模块

```
service/platform/
├── PlatformUploadService.java        # 上传编排 (策略模式分发)
├── PlatformAccountService.java       # 账号管理
├── BilibiliUploadService.java        # B站 Open API
├── DouyinUploadService.java          # 抖音 Open API
├── KuaishouUploadService.java        # 快手 Open API
├── XiaohongshuUploadService.java     # Playwright 自动化
├── WechatChannelsUploadService.java  # Playwright 自动化
└── BrowserAutomationService.java     # Playwright 公共逻辑
```

**Open API 上传流程** (B站/抖音/快手)：

```
检查 Token → (过期则刷新) → 预上传获取凭证 → 分片上传 → 完成上传
  → 提交视频信息 (标题/描述/标签/封面) → 轮询审核状态
```

**浏览器自动化流程** (小红书/视频号)：

```
启动 Chromium → 注入保存的 Cookie → 导航到创作者上传页
  → 填写表单 → 上传文件 → 点击发布 → 确认成功 → 保存更新的 Cookie
```

验证码处理：暂停任务，WebSocket 通知用户手动处理。

### 4.4 任务队列

```
queue/
├── TaskQueueService.java      # Redis List 实现的任务队列
├── TaskConsumer.java           # 消费者，从队列取任务分发执行
└── TaskEventPublisher.java    # 发布进度事件 → WebSocket 层转发
```

使用 Redis `BRPOPLPUSH` 实现可靠队列，执行完成后从处理中列表移除。

---

## 5. API 设计

### 5.1 项目管理

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/projects | 创建项目 |
| GET | /api/projects | 项目列表 (分页) |
| GET | /api/projects/{id} | 项目详情 |
| PUT | /api/projects/{id} | 更新项目 |
| DELETE | /api/projects/{id} | 删除项目 |
| POST | /api/projects/{id}/process | 启动全流程处理 |
| GET | /api/projects/{id}/status | 处理状态概览 |

### 5.2 视频管理

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/projects/{pid}/videos | 上传视频 (multipart) |
| GET | /api/projects/{pid}/videos | 视频列表 |
| DELETE | /api/projects/{pid}/videos/{vid} | 删除视频 |
| GET | /api/projects/{pid}/videos/{vid}/stream | 视频流预览 |
| POST | /api/projects/{pid}/videos/{vid}/analyze | 触发分析 |

### 5.3 片段管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/projects/{pid}/segments | 片段列表 |
| PUT | /api/projects/{pid}/segments/{id} | 更新片段 (选中/排序) |
| PUT | /api/projects/{pid}/segments/batch | 批量更新 |
| POST | /api/projects/{pid}/segments/auto-select | AI 自动选择 |

### 5.4 AI 导演

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/ai/transcribe/{videoId} | 语音转文字 |
| POST | /api/ai/detect-highlights/{pid} | 高光检测 |
| POST | /api/ai/generate-metadata/{pid} | 生成标题/描述/标签 |
| POST | /api/ai/suggest-bgm/{pid} | 推荐 BGM |
| POST | /api/ai/select-cover/{pid} | AI 选封面 |

### 5.5 输出视频

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/projects/{pid}/outputs | 输出列表 |
| GET | /api/projects/{pid}/outputs/{id}/stream | 预览 |
| GET | /api/projects/{pid}/outputs/{id}/download | 下载 |
| POST | /api/projects/{pid}/outputs/render | 渲染 |
| POST | /api/projects/{pid}/outputs/adapt | 平台适配 |

### 5.6 平台 & 上传

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/platform-accounts | 账号列表 |
| POST | /api/platform-accounts | 添加账号 |
| DELETE | /api/platform-accounts/{id} | 删除账号 |
| POST | /api/platform-accounts/{id}/verify | 验证账号 |
| POST | /api/upload | 上传到平台 |
| GET | /api/upload/records | 上传记录 |
| POST | /api/upload/records/{id}/retry | 重试上传 |

### 5.7 模板 & BGM

| 方法 | 路径 | 说明 |
|------|------|------|
| GET/POST/PUT/DELETE | /api/templates | 模板 CRUD |
| GET/POST/DELETE | /api/bgm | BGM CRUD |
| GET | /api/bgm/{id}/stream | BGM 预听 |

### 5.8 WebSocket

| 端点 | 订阅 | 说明 |
|------|------|------|
| /ws (SockJS) | /topic/tasks/{taskId}/progress | 任务进度 |
| | /topic/projects/{pid}/status | 项目状态变更 |
| | /user/queue/notifications | 用户通知 |

---

## 6. 前端页面设计

### 6.1 页面结构

```
App (AppLayout: 左侧导航 + 顶栏 + 内容区)
├── /                        Dashboard          项目总览卡片
├── /projects/:id            ProjectEditor      核心编辑器
│   ├── VideoPlayer          视频预览播放器
│   ├── Timeline             片段时间线 (可视化选择)
│   ├── AiControlPanel       AI 功能操控面板
│   ├── EditConfigPanel      剪辑配置 (转场/字幕/BGM)
│   └── OutputPreviewPanel   各平台输出预览
├── /uploads                 UploadManagement   上传记录管理
├── /settings/platforms      PlatformAccounts   平台账号管理
├── /tasks                   TaskMonitor        任务实时监控
├── /templates               Templates          模板管理
└── /bgm                     BgmLibrary         BGM 音乐库
```

### 6.2 核心交互 — 项目编辑器

```
┌──────────────────────────────────────────────────────────────┐
│ ◀ 返回   项目名称: Vlog 第42期                    [渲染] [上传] │
├──────────┬──────────────────────────────────┬────────────────┤
│ 源视频    │         视频预览播放器             │   AI 控制面板  │
│          │  ┌────────────────────────────┐  │               │
│ ▶ clip1  │  │                            │  │ [转录字幕]    │
│   clip2  │  │        ▶ 播放器             │  │ [检测高光]    │
│   clip3  │  │                            │  │ [生成文案]    │
│          │  └────────────────────────────┘  │ [推荐BGM]     │
│          │                                  │ [选择封面]    │
│          ├──────────────────────────────────┤               │
│          │  时间线 (片段可视化)               │ ─────────── │
│          │  ┌──┐ ┌────┐ ┌──┐ ┌──────┐     │  剪辑配置    │
│          │  │▓▓│ │░░░░│ │▓▓│ │▓▓▓▓▓▓│     │  转场: 淡入淡出│
│          │  └──┘ └────┘ └──┘ └──────┘     │  字幕: 开启   │
│          │  0:00      1:00      2:00       │  BGM: 轻松    │
├──────────┴──────────────────────────────────┼────────────────┤
│ 输出预览                                     │               │
│ [抖音 9:16] [B站 16:9] [小红书 3:4]           │               │
└─────────────────────────────────────────────┴────────────────┘
▓▓ = 选中的片段   ░░ = 未选中的片段
```

---

## 7. 文件存储策略

```
{base-path}/                         # 默认 d:/clipping-data/
├── uploads/                         # 原始上传
│   └── {projectId}/
│       └── {videoId}.{ext}
├── processed/                       # 处理产物
│   └── {projectId}/
│       └── {taskId}/
│           ├── clips/               # 切割的片段
│           ├── subtitles/           # SRT/ASS 字幕
│           ├── covers/              # 候选封面
│           └── output/              # 最终输出
├── temp/                            # 临时文件 (自动清理)
└── bgm/                             # BGM 音乐库
```

---

## 8. 后端项目结构

```
clipping-server/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/clipping/
    │   │   ├── ClippingApplication.java
    │   │   ├── config/
    │   │   │   ├── AsyncConfig.java
    │   │   │   ├── WebConfig.java
    │   │   │   ├── WebSocketConfig.java
    │   │   │   ├── StorageConfig.java
    │   │   │   └── RedisConfig.java
    │   │   ├── controller/
    │   │   │   ├── ProjectController.java
    │   │   │   ├── VideoController.java
    │   │   │   ├── SegmentController.java
    │   │   │   ├── TaskController.java
    │   │   │   ├── OutputController.java
    │   │   │   ├── AiDirectorController.java
    │   │   │   ├── PlatformAccountController.java
    │   │   │   ├── UploadController.java
    │   │   │   ├── TemplateController.java
    │   │   │   └── BgmController.java
    │   │   ├── service/
    │   │   │   ├── ProjectService.java
    │   │   │   ├── VideoService.java
    │   │   │   ├── SegmentService.java
    │   │   │   ├── TaskService.java
    │   │   │   ├── OutputService.java
    │   │   │   ├── TemplateService.java
    │   │   │   └── BgmService.java
    │   │   ├── service/ai/
    │   │   │   ├── AiDirectorService.java
    │   │   │   ├── TranscriptionService.java
    │   │   │   ├── ContentAnalysisService.java
    │   │   │   ├── BgmMatchingService.java
    │   │   │   └── CoverSelectionService.java
    │   │   ├── service/video/
    │   │   │   ├── VideoProcessingService.java
    │   │   │   ├── VideoAnalysisService.java
    │   │   │   ├── ClippingService.java
    │   │   │   ├── SubtitleService.java
    │   │   │   ├── TransitionService.java
    │   │   │   ├── AudioMixingService.java
    │   │   │   └── PlatformAdaptationService.java
    │   │   ├── service/platform/
    │   │   │   ├── PlatformUploadService.java
    │   │   │   ├── PlatformAccountService.java
    │   │   │   ├── BilibiliUploadService.java
    │   │   │   ├── DouyinUploadService.java
    │   │   │   ├── KuaishouUploadService.java
    │   │   │   ├── XiaohongshuUploadService.java
    │   │   │   ├── WechatChannelsUploadService.java
    │   │   │   └── BrowserAutomationService.java
    │   │   ├── engine/
    │   │   │   ├── FfmpegExecutor.java
    │   │   │   ├── FfmpegCommandBuilder.java
    │   │   │   ├── FfprobeAnalyzer.java
    │   │   │   └── ProcessResult.java
    │   │   ├── queue/
    │   │   │   ├── TaskQueueService.java
    │   │   │   ├── TaskConsumer.java
    │   │   │   └── TaskEventPublisher.java
    │   │   ├── model/
    │   │   │   ├── entity/
    │   │   │   │   ├── User.java
    │   │   │   │   ├── Project.java
    │   │   │   │   ├── SourceVideo.java
    │   │   │   │   ├── VideoSegment.java
    │   │   │   │   ├── ProcessingTask.java
    │   │   │   │   ├── OutputVideo.java
    │   │   │   │   ├── PlatformAccount.java
    │   │   │   │   ├── UploadRecord.java
    │   │   │   │   ├── EditingTemplate.java
    │   │   │   │   └── BgmTrack.java
    │   │   │   ├── dto/      (Request/Response DTOs)
    │   │   │   └── enums/    (ProjectStatus, TaskType, Platform, ...)
    │   │   ├── repository/   (Spring Data JPA Repositories)
    │   │   ├── websocket/
    │   │   │   ├── TaskProgressHandler.java
    │   │   │   └── NotificationHandler.java
    │   │   └── util/
    │   │       ├── FileUtils.java
    │   │       ├── EncryptionUtils.java
    │   │       └── TimeUtils.java
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/
    │           └── V1__initial_schema.sql
    └── test/
        └── java/com/clipping/
```

## 9. 前端项目结构

```
clipping-web/
├── package.json
├── vite.config.ts
├── tsconfig.json
├── index.html
└── src/
    ├── main.tsx
    ├── App.tsx
    ├── api/                          # API 调用层
    │   ├── client.ts                 # Axios 实例配置
    │   ├── projectApi.ts
    │   ├── videoApi.ts
    │   ├── taskApi.ts
    │   ├── uploadApi.ts
    │   ├── platformApi.ts
    │   ├── templateApi.ts
    │   └── bgmApi.ts
    ├── stores/                       # Zustand 状态管理
    │   ├── projectStore.ts
    │   ├── taskStore.ts
    │   └── uiStore.ts
    ├── hooks/                        # 自定义 Hooks
    │   ├── useWebSocket.ts
    │   ├── useTaskProgress.ts
    │   └── useVideoPlayer.ts
    ├── pages/                        # 页面模块
    │   ├── Dashboard/
    │   ├── ProjectEditor/
    │   │   ├── index.tsx
    │   │   ├── VideoPlayer.tsx
    │   │   ├── Timeline.tsx
    │   │   ├── SegmentBlock.tsx
    │   │   ├── AiControlPanel.tsx
    │   │   ├── EditConfigPanel.tsx
    │   │   └── OutputPreviewPanel.tsx
    │   ├── UploadManagement/
    │   ├── PlatformAccounts/
    │   ├── TaskMonitor/
    │   ├── Templates/
    │   └── BgmLibrary/
    ├── components/                   # 公共组件
    │   ├── Layout/
    │   │   ├── AppLayout.tsx
    │   │   └── Sidebar.tsx
    │   ├── VideoUploader.tsx
    │   ├── PlatformIcon.tsx
    │   ├── StatusBadge.tsx
    │   └── ProgressBar.tsx
    ├── types/                        # TypeScript 类型
    │   ├── project.ts
    │   ├── video.ts
    │   ├── task.ts
    │   ├── platform.ts
    │   └── template.ts
    └── utils/
        ├── formatters.ts
        └── constants.ts
```

---

## 10. 安全设计

| 关注点 | 方案 |
|--------|------|
| Token/Cookie 存储 | AES-256-GCM 加密，密钥从环境变量读取 |
| 文件上传校验 | Magic bytes 验证文件类型，拒绝非视频文件 |
| 路径安全 | 规范化路径，防止目录遍历攻击 |
| API 认证 | Spring Security + JWT |
| CORS | 仅允许前端域名 |
| 敏感配置 | 通过环境变量注入，不硬编码 |

---

## 11. 部署架构

```
开发环境:
  前端: npm run dev (Vite, :5173) → 代理 API 到 :8080
  后端: mvn spring-boot:run (:8080)
  数据库: PostgreSQL (:5432)
  缓存: Redis (:6379)
  依赖: FFmpeg (系统 PATH), Chromium (Playwright 自动下载)

生产环境:
  前端: nginx 托管 dist/ 静态文件
  后端: java -jar clipping-server.jar
  数据库: PostgreSQL (独立服务器或云 RDS)
  缓存: Redis (独立实例)
```
