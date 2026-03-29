# Clipping — AI 智能视频剪辑 & 多平台自动分发系统

> 上传原始素材，AI 自动完成剪辑、字幕、配乐，一键分发到抖音、B站、小红书、快手、视频号。

---

## 功能概览

- **AI 自动剪辑** — FFmpeg 场景检测 + GPT-4o 高光识别，自动筛选精彩片段
- **语音转字幕** — Whisper API 转录，自动烧录字幕到视频
- **内容生成** — AI 针对不同平台风格生成标题、描述、话题标签
- **BGM & 转场** — 从内置音乐库匹配配乐，支持多种转场效果
- **多平台适配** — 自动按平台规格（分辨率/比例/时长）生成对应版本
- **一键上传** — 抖音/B站/快手通过 OAuth API，小红书/视频号通过浏览器自动化
- **实时进度** — WebSocket 推送所有任务进度到前端

---

## 技术栈

| 层次 | 技术 |
|------|------|
| 后端 | Java 21 · Spring Boot 3.3 · Spring Security · Spring WebSocket |
| 数据库 | MySQL 8 · Flyway 迁移 · Spring Data JPA |
| 缓存/队列 | Redis · Redisson 3.36 |
| 视频处理 | FFmpeg (CLI via ProcessBuilder) |
| AI | OpenAI GPT-4o · Whisper-1 |
| 浏览器自动化 | Playwright for Java 1.48 |
| 前端 | React 18 · TypeScript · Vite 6 |
| UI | Ant Design 5 · Zustand · React Router 6 |
| 实时通信 | SockJS · STOMP |

---

## 目录结构

```
clipping/
├── clipping-server/          # Spring Boot 后端（端口 8080）
│   └── src/main/
│       ├── java/com/clipping/
│       │   ├── controller/   # REST API 控制器
│       │   ├── service/      # 业务逻辑（视频处理、AI、上传）
│       │   ├── entity/       # JPA 实体
│       │   └── repository/   # 数据访问层
│       └── resources/
│           ├── application.yml
│           └── db/migration/ # Flyway SQL 迁移文件
├── clipping-web/             # React 前端（端口 5173）
│   └── src/
│       ├── pages/            # 页面组件
│       ├── components/       # 通用组件
│       ├── api/              # Axios 请求封装
│       └── store/            # Zustand 状态管理
└── docs/                     # 需求文档、设计文档、使用说明
```

---

## 快速开始

### 前置依赖

| 依赖 | 版本要求 | 说明 |
|------|---------|------|
| Java | 21+ | 后端运行环境 |
| Node.js | 18+ | 前端构建 |
| MySQL | 8.0+ | 主数据库 |
| Redis | 6.0+ | 任务队列 |
| FFmpeg | 最新版 | 视频处理核心 |
| OpenAI API Key | — | GPT-4o + Whisper |

**安装 FFmpeg（Windows）：**

```bash
# 下载并解压到 D:/ffmpeg/，确保以下文件存在：
D:/ffmpeg/bin/ffmpeg.exe
D:/ffmpeg/bin/ffprobe.exe
```

### 1. 数据库初始化

```sql
CREATE DATABASE clipping CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> Flyway 会在服务启动时自动执行 `db/migration/` 下的 SQL 脚本，无需手动建表。

### 2. 配置环境变量

在 `clipping-server/src/main/resources/application.yml` 中配置，或通过环境变量覆盖：

```bash
# 必填
export OPENAI_API_KEY=sk-xxxxxxxxxxxxxxxxxxxx

# 按需修改（以下为默认值）
export DB_PASSWORD=Admin_1234
export REDIS_HOST=localhost
export REDIS_PORT=6379
export STORAGE_PATH=d:/clipping-data
export FFMPEG_PATH=D:/ffmpeg/bin/ffmpeg.exe
export FFPROBE_PATH=D:/ffmpeg/bin/ffprobe.exe
```

### 3. 启动后端

```bash
cd clipping-server
mvn spring-boot:run
```

后端启动后监听 `http://localhost:8080`。

### 4. 启动前端

```bash
cd clipping-web
npm install
npm run dev
```

浏览器访问 `http://localhost:5173`。

---

## 核心工作流

```
1. 创建项目
       ↓
2. 上传视频素材（MP4 / MOV / AVI / MKV，单文件最大 10GB）
       ↓
3. AI 分析
   ├── Whisper  → 语音转字幕（SRT）
   ├── FFmpeg   → 场景检测
   └── GPT-4o   → 高光片段识别 + 标题/描述/标签生成
       ↓
4. 用户预览 & 调整（选择/排序片段，配置转场/BGM/字幕）
       ↓
5. 渲染输出（按平台规格生成多版本）
       ↓
6. 一键上传到目标平台
       ↓
7. 实时追踪上传 & 审核状态
```

---

## 支持平台

| 平台 | 上传方式 | 比例 | 最长时长 | 最大文件 |
|------|---------|------|---------|---------|
| 抖音 | OAuth2 API | 9:16 / 1:1 / 16:9 | 15 分钟 | 4 GB |
| B站 | OAuth2 API | 16:9 / 4:3 | 480 分钟 | 8 GB |
| 快手 | OAuth2 API | 9:16 / 16:9 | 10 分钟 | 4 GB |
| 小红书 | 浏览器自动化 | 3:4 / 9:16 / 1:1 | 15 分钟 | 5 GB |
| 视频号 | 浏览器自动化 | 16:9 / 9:16 / 6:7 | 30 分钟 | 4 GB |

---

## API 端点

| 资源 | 路径 | 说明 |
|------|------|------|
| 项目 | `GET/POST /api/projects` | 项目 CRUD |
| 视频 | `POST /api/projects/{id}/videos` | 上传素材 |
| 片段 | `GET/PUT /api/projects/{id}/segments` | 管理剪辑片段 |
| AI | `POST /api/ai/transcribe` | 语音转录 |
| AI | `POST /api/ai/detect-highlights` | 高光检测 |
| AI | `POST /api/ai/generate-metadata` | 生成标题/描述 |
| 输出 | `POST /api/projects/{id}/outputs` | 触发渲染 |
| 平台账号 | `GET/POST /api/platform-accounts` | 绑定/管理账号 |
| 上传 | `POST /api/upload` | 触发平台上传 |
| 上传记录 | `GET /api/upload/records` | 查询上传历史 |
| 任务 | `GET /api/tasks` | 查询任务状态 |
| WebSocket | `/ws` (STOMP) | 实时进度推送 |

---

## 文件存储

```
${STORAGE_PATH}/              # 默认 d:/clipping-data/
├── uploads/{projectId}/      # 原始上传素材
├── processed/{projectId}/
│   ├── clips/                # 剪切后的片段
│   ├── subtitles/            # SRT 字幕文件
│   ├── covers/               # 封面候选帧
│   └── output/               # 最终渲染视频
├── temp/                     # 临时文件（自动清理）
└── bgm/                      # 背景音乐库
```

---

## 数据库表

| 表名 | 说明 |
|------|------|
| `app_user` | 用户账号 |
| `project` | 创作项目 |
| `source_video` | 上传的原始素材 |
| `video_segment` | 检测到的剪辑片段 |
| `processing_task` | 异步任务（转录/检测/渲染） |
| `output_video` | 渲染输出的视频（含各平台版本） |
| `platform_account` | 绑定的平台账号（Token/Cookie 加密存储） |
| `upload_record` | 平台上传历史与状态 |
| `editing_template` | 剪辑风格模板 |
| `bgm_track` | BGM 音乐库 |

---

## 生产部署

```bash
# 构建前端
cd clipping-web && npm run build
# 静态文件输出到 dist/，由 Nginx 托管

# 构建后端
cd clipping-server && mvn package -DskipTests
java -jar target/clipping-server-1.0.0-SNAPSHOT.jar
```

生产环境建议通过环境变量注入所有敏感配置，避免将 API Key 和数据库密码写入配置文件。

---

## 文档

- [使用说明](docs/使用说明.md) — 完整操作流程（上传 → 剪辑 → 上传到平台）
- [需求文档](docs/PRD-需求文档.md) — 功能需求与里程碑
- [系统设计](docs/design.md) — 架构设计文档

---

## License

MIT
