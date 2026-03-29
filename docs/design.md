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

## 10. Service 层调用链

本节描述系统中四条主要业务调用链，每一步包含：入参、出参、设计说明。

**图例：**

| 标记 | 含义 |
|------|------|
| `[LLM: Whisper-1]` | 调用 OpenAI Whisper 语音转文字模型（远程 API，按时长计费） |
| `[LLM: GPT-4o]` | 调用 OpenAI GPT-4o 大语言模型（远程 API，按 token 计费） |
| `[LOCAL: FFmpeg]` | 调用本地 FFmpeg 进程（命令行工具，无网络，无费用） |
| `[LOCAL: ffprobe]` | 调用本地 ffprobe 进程（视频元数据探测，无网络，无费用） |
| `[LOCAL: DB]` | 读写本地 PostgreSQL 数据库（无网络，无费用） |

---

### 10.1 视频上传链

**触发:** `POST /api/projects/{pid}/videos`

```
VideoController.upload(projectId, MultipartFile)
  └─► VideoService.upload(projectId, file)
        ├─ 1. 存储文件到磁盘
        │     入参: MultipartFile（原始文件名、字节流）
        │     出参: 本地绝对路径 (uploads/{projectId}/{uuid}.{ext})
        │     设计: UUID 重命名避免文件名冲突和路径遍历风险
        │
        ├─ 2. 写 SourceVideo 记录到 DB（状态: UPLOADED）
        │     入参: projectId, filePath, fileSize, originalName
        │     出参: SourceVideo.id（后续所有操作的锚点）
        │
        ├─ 3. 返回 VideoUploadResponse 给前端（不等分析完成）
        │     出参: id, filePath, status=UPLOADED, hasTranscript=false
        │
        └─ 4. [异步] VideoService.analyzeAsync(videoId, filePath)
              └─► [LOCAL: ffprobe] FfprobeAnalyzer.analyze(filePath)
                    入参: 本地视频文件路径
                    出参: Map<duration, width, height, fps, videoCodec, formatName>
                    设计: ffprobe -print_format json，进程隔离，崩溃不影响主线程
              └─ [LOCAL: DB] 回写 SourceVideo（状态: ANALYZING → ANALYZED）
                    入参: 上述 Map
                    出参: duration_ms, width, height, fps, codec, format 写入 DB
                    设计: 失败置为 ERROR，前端可轮询状态重试
```

**为什么这样设计：**
文件保存是同步的（前端需要立即拿到 videoId），元数据分析是异步的（ffprobe 可能耗时数秒），两者解耦让上传接口响应始终在 200ms 内返回。

---

### 10.2 AI 导演链（核心）

**触发:** 前端分步手动触发，或调用 `AiDirectorService.processProject()` 一键全流程

```
AiDirectorService.processProject(projectId)
  │
  ├─ Step 1: [for each videoId] TranscriptionService.transcribe(videoId)
  │   │   入参: videoId → 查出 SourceVideo.filePath, durationMs
  │   │
  │   ├─ 1a. [LOCAL: FFmpeg] FfmpegExecutor（提取音频 MP3）
  │   │       入参: 视频路径, temp/audio_{videoId}_{ts}.mp3
  │   │       命令: ffmpeg -i {video} -vn -acodec libmp3lame -q:a 2 {mp3}
  │   │       出参: temp MP3 文件路径
  │   │       设计: MP3 VBR q:a=2 约 190kbps，平衡音质与文件大小；转录完成后立即删除临时文件
  │   │
  │   ├─ 1b. [LLM: Whisper-1] OpenAiClient.transcribeAudio(audioFile)
  │   │       入参: MP3 文件 + language=zh
  │   │       出参: verbose_json { "text": "...", "segments": [{"start", "end", "text"}] }
  │   │       设计: verbose_json 格式同时返回全文和时间戳，一次请求满足字幕和转录两个需求
  │   │
  │   ├─ 1c. [LOCAL] 解析响应 → 生成 SRT
  │   │       入参: segments 数组
  │   │       出参: SRT 字符串（HH:MM:SS,mmm --> HH:MM:SS,mmm\n文本）
  │   │
  │   └─ 1d. [LOCAL: DB] 持久化
  │           入参: transcript（全文）、transcriptSrt（SRT）
  │           出参: SourceVideo.transcript + transcriptSrt 写入 DB
  │           设计: 后续 GPT 调用均从 DB 读取，避免重复调用 Whisper
  │
  ├─ Step 2: ContentAnalysisService.detectHighlights(projectId)
  │   │   前提: Step 1 必须先完成（无 transcript 的视频自动跳过）
  │   │   入参: projectId → 查出所有 SourceVideo.transcript + durationMs
  │   │
  │   ├─ 2a. [LOCAL] 组装 userPrompt
  │   │       入参: transcript 文本 + durationMs
  │   │       出参: "Video transcript:\n{text}\n\nVideo duration: {ms} ms"
  │   │
  │   ├─ 2b. [LLM: GPT-4o] OpenAiClient.chatComplete(HIGHLIGHT_SYSTEM_PROMPT, userPrompt)
  │   │       System: 扮演专业视频编辑，只返回 JSON 数组，不附加任何解释
  │   │       出参: [{"start_ms":3000,"end_ms":18000,"score":0.92,"reason":"..."}]
  │   │       规则: 3-8 个片段，每段 5-60 秒，score 越高越精彩
  │   │       设计: 要求模型只输出 JSON（no additional text），并在解析前剥离 markdown code fence
  │   │
  │   └─ 2c. [LOCAL: DB] 解析 + 持久化 VideoSegment
  │           入参: JSON 数组
  │           出参: VideoSegment { sourceVideoId, startMs, endMs, type=HIGHLIGHT,
  │                               score, label=reason, selected=false, sortOrder=i }
  │           设计: selected=false，由用户在 Timeline 手动确认；sortOrder 保留 GPT 推荐排序
  │
  ├─ Step 3: BgmMatchingService.suggestBgm(projectId)
  │   │   入参: projectId → 汇总所有有效 transcript
  │   │
  │   ├─ 3a. [LLM: GPT-4o] OpenAiClient.chatComplete(MOOD_SYSTEM_PROMPT, transcript)
  │   │       System: 扮演音乐监督，只返回 JSON 对象
  │   │       出参: {"mood":"energetic","genre":"electronic"}
  │   │       mood 选项: happy/sad/energetic/calm/romantic/tense/inspirational/funny/dramatic
  │   │       genre 选项: pop/electronic/classical/jazz/rock/folk/ambient/hip-hop/cinematic
  │   │       设计: GPT 不直接返回歌曲，只返回语义标签，再用标签查本地库，避免版权和幻觉问题
  │   │
  │   ├─ 3b. [LOCAL: DB] BgmTrackRepository 查询（优先级: mood+genre > mood > genre）
  │   │       入参: mood, genre
  │   │       出参: List<BgmTrack>（最多 5 条）
  │   │
  │   └─ 3c. [LOCAL: DB] 兜底: 无匹配时返回所有 isRoyaltyFree=true 的曲目（limit 5）
  │           设计: 保证始终有返回，不让用户看到空列表
  │
  └─ Step 4: CoverSelectionService.selectCover(projectId)
        入参: projectId → 取第一个 SourceVideo.filePath + durationMs
        │
        ├─ 4a. [LOCAL] 计算时间戳 = durationMs / 3（跳过片头黑屏）
        │
        └─ 4b. [LOCAL: FFmpeg] FfmpegExecutor（提取单帧 JPEG）
                命令: ffmpeg -ss {ts} -i {video} -frames:v 1 -q:v 2 {cover.jpg}
                入参: 视频路径, 时间戳, processed/project_{id}/cover_{ts}.jpg
                出参: 封面绝对路径
                设计: 1/3 处通常已进入正片内容，-q:v 2 高质量 JPEG；
                      未来可替换为 GPT-4o Vision 多候选帧评分
```

**为什么这样设计：**

- 转录是唯一的强依赖前置步骤，其余三步互相独立，任一失败不阻断其他步骤
- transcript 存入 DB 而非内存传递，天然支持单步重试和断点续跑
- GPT 只做"语义判断"，不直接操作文件——高光检测返回时间戳、BGM 推荐返回标签，实际的文件操作全部由 FFmpeg 完成

---

### 10.3 视频渲染链

**触发:** `VideoProcessingService.processProject(projectId)` 或 `renderForPlatform()`

```
VideoProcessingService.processProject(projectId)
  │   入参: projectId
  │   前提: VideoSegment.selected=true 的片段必须存在
  │
  ├─ Step 1: [LOCAL: DB] ClippingService.clipSegments(projectId, segmentIds)
  │   │   入参: projectId, 有序 segmentId 列表
  │   │         → 查 VideoSegment(startMs, endMs, sourceVideoId)
  │   │         → 查 SourceVideo.filePath
  │   │
  │   ├─ 1a. [LOCAL: FFmpeg] 逐段提取（stream copy，不重编码）
  │   │       命令: ffmpeg -ss {start} -i {src} -t {duration} -c copy {clip_i.mp4}
  │   │       出参: temp/clip_{projectId}_{ts}/clip_{i}.mp4
  │   │       设计: input-side seeking（-ss 在 -i 之前）速度最快，精度在关键帧级别（足够）
  │   │
  │   └─ 1b. [LOCAL: FFmpeg] concat demuxer 合并（stream copy）
  │           命令: ffmpeg -f concat -safe 0 -i list.txt -c copy {clipped.mp4}
  │           出参: processed/project_{id}/clipped_{ts}.mp4
  │           设计: stream copy 无损拼接，速度快；适合此处因后续步骤会重编码
  │
  ├─ Step 2: TransitionService.addTransitions([clippedPath], "fade")
  │   │   入参: clip 路径列表, 转场类型（默认 fade）
  │   │
  │   ├─ 2a. [LOCAL: ffprobe] 探测每段时长
  │   │       出参: List<Double> durations（秒）
  │   │
  │   ├─ 2b. [LOCAL: FFmpeg] xfade filter_complex（0.5 秒淡变）
  │   │       计算 offset_n = Σ(duration_0..n-1) - n × 0.5
  │   │       命令: [0:v][1:v]xfade=transition=fade:duration=0.5:offset={off}[v01];...
  │   │       视频: 逐段 xfade 链式连接；音频: concat filter 直接拼接
  │   │       出参: temp/transition_{ts}.mp4
  │   │
  │   └─ 2c. [LOCAL: FFmpeg] 兜底: xfade 失败则退回 concat demuxer（无转场）
  │           设计: FFmpeg < 4.3 不支持 xfade，降级保证不崩溃
  │
  ├─ Step 3: SubtitleService.burnSubtitles(videoPath, srtContent)
  │   │   入参: 视频路径, 合并后 SRT 字符串（时间戳已按累计偏移调整）
  │   │         SRT 由 VideoProcessingService.buildCombinedSrt() 构建：
  │   │         拼接各片段 transcript，时间戳从 0 开始累加
  │   │
  │   ├─ 3a. [LOCAL] 写临时 SRT 文件
  │   │
  │   └─ 3b. [LOCAL: FFmpeg] subtitles filter 硬字幕烧录
  │           命令: ffmpeg -i {video} -vf subtitles={srt} -c:a copy {output.mp4}
  │           出参: temp/{base}_subtitled.mp4
  │           设计: 硬字幕（烧录进像素）无需播放器支持，社媒平台通用；
  │                 跳过条件：所有选中片段均无 transcript
  │
  ├─ Step 4: AudioMixingService.mixBgm(videoPath, bgmPath, volume=0.2)
  │   │   入参: 视频路径, BGM 文件路径, 音量系数（默认 0.2）
  │   │
  │   └─ [LOCAL: FFmpeg] amix filter（人声全量 + BGM 20%）
  │           filter: [1:a]volume=0.20,aloop=loop=-1:size=MAX[bgm];
  │                   [0:a][bgm]amix=inputs=2:duration=first:normalize=0[aout]
  │           命令: -map 0:v -map [aout] -c:v copy -c:a aac -b:a 192k
  │           出参: temp/bgm_{ts}.mp4
  │           设计: aloop 让短 BGM 循环填满视频时长；normalize=0 保持人声响度不变；
  │                 跳过条件：BGM 库为空
  │
  └─ Step 5: [for each Platform] PlatformAdaptationService.adaptForPlatform(videoPath, platform)
        入参: 视频路径, Platform 枚举
        分辨率映射:
          BILIBILI   → 1920×1080（16:9 横屏）
          XIAOHONGSHU→ 1080×1440（3:4 竖屏）
          其余平台   → 1080×1920（9:16 竖屏）
        │
        ├─ [LOCAL: FFmpeg] scale+pad filter（保持原比例，黑边填充）
        │   filter: scale={W}:{H}:force_original_aspect_ratio=decrease,
        │           pad={W}:{H}:(ow-iw)/2:(oh-ih)/2:black
        │   命令: -c:v libx264 -crf 18 -preset fast -c:a aac -b:a 192k
        │   出参: temp/adapted_{platform}_{ts}.mp4
        │   设计: scale 先缩放不裁剪，pad 再补黑边，确保内容完整不变形；
        │         CRF 18 高质量，preset fast 速度优先
        │
        └─ [LOCAL: DB] 保存 OutputVideo 记录（projectId, platform, filePath）
```

**为什么这样设计：**

- 每步输出路径传给下一步作为输入，形成"管道"——中间产物均为文件，崩溃可从任意步骤重新开始
- 拼接和转场尽量 stream copy（快），只在"需要修改像素"的步骤（字幕、平台适配）才重编码
- 平台适配用 scale+pad 而非 crop，确保内容不被截断——用户拍摄的画面比平台要求窄时也能完整展示

---

### 10.4 文案生成链

**触发:** `POST /api/ai/generate-metadata/{projectId}?platform=DOUYIN`

```
AiDirectorController.generateMetadata(projectId, platform)
  └─► AiDirectorService.generateMetadata(projectId, platform)
        ├─ title  ← ContentAnalysisService.generateTitle(projectId, platform)
        ├─ desc   ← ContentAnalysisService.generateDescription(projectId, platform)
        └─ tags   ← ContentAnalysisService.generateTags(projectId, platform)
              │   （三次调用，每次内部均调用同一个私有方法 generateMetadata()）
              │
              └─► ContentAnalysisService.generateMetadata(projectId, platform)  [私有]
                    ├─ [LOCAL: DB] aggregateTranscript(projectId)
                    │   入参: projectId → 查所有 SourceVideo.transcript
                    │   出参: 拼接后全文字符串
                    │   设计: 多视频项目将所有转录拼接，让 GPT 感知完整内容
                    │
                    └─► [LLM: GPT-4o] OpenAiClient.chatComplete(METADATA_SYSTEM_PROMPT, userPrompt)
                            userPrompt: "Platform: {DOUYIN}\nTranscript:\n{text}"
                            出参: {"title":"...","description":"...","tags":["..."]}
                            平台规则内嵌 System Prompt:
                              DOUYIN     → title≤30字, desc≤200字, 5-10 热门标签
                              BILIBILI   → title≤80字, desc≤500字, 5-10 标签
                              KUAISHOU   → title≤30字, desc≤150字, 5-8 标签
                              XIAOHONGSHU→ title≤30字含emoji, desc≤500字, 8-15 个#标签
                              WECHAT     → title≤30字, desc≤200字, 5-8 标签
                            设计: 平台差异化规则在 System Prompt 中声明，单次请求生成三个字段，
                                  减少 API 调用次数；title/desc/tags 拆分为三个独立方法对外暴露，
                                  便于前端按需单独获取
```

**注意：当前 generateTitle / generateDescription / generateTags 三次调用会各触发一次 GPT 请求（每次各调一遍 generateMetadata 私有方法），存在重复调用的浪费。这是已知设计债务，可优化为一次调用缓存结果。**

---

### 10.5 调用链全局关系图

```
图例: ══► 调用大模型(LLM)    ──► 调用本地工具/DB

用户上传视频
    │
    ▼
VideoService.upload ──[async]──► VideoService.analyzeAsync ──► [LOCAL: ffprobe] FfprobeAnalyzer
    │ 返回 videoId
    │
    ▼ (用户触发)
TranscriptionService.transcribe ──► [LOCAL: FFmpeg] 提取MP3 ══► [LLM: Whisper-1]
    │ transcript + SRT 写 DB
    │
    ├══► [LLM: GPT-4o] ContentAnalysisService.detectHighlights ──► [LOCAL: DB] VideoSegment
    │
    ├══► [LLM: GPT-4o] BgmMatchingService.suggestBgm ──► [LOCAL: DB] BgmTrackRepository
    │
    ├──► [LOCAL: FFmpeg] CoverSelectionService.selectCover（截帧，无 LLM）
    │
    └══► [LLM: GPT-4o] ContentAnalysisService.generateMetadata ──► 标题/描述/标签

用户在 Timeline 选中片段后（全程无 LLM，纯本地处理）
    │
    ▼
VideoProcessingService.processProject
    ├── [LOCAL: FFmpeg] ClippingService（stream copy 剪切）
    ├── [LOCAL: FFmpeg] TransitionService（xfade 转场）
    ├── [LOCAL: FFmpeg] SubtitleService（subtitles filter 烧录）
    ├── [LOCAL: FFmpeg] AudioMixingService（amix BGM 混音）
    └── [LOCAL: FFmpeg] PlatformAdaptationService（scale+pad） × 5 平台 ──► [LOCAL: DB] OutputVideo
```

---

## 11. 安全设计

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
