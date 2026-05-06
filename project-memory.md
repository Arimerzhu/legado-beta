# Project Memory

## Project Overview

Legado（阅读）是一个开源的 Android 小说/书籍阅读器，使用 Kotlin + Android（Gradle 构建），模块化架构。核心功能包括自定义书源抓取网络小说、本地书籍阅读（TXT/EPUB/PDF）、RSS 订阅等。项目位于 `legado-beta` 子目录。

## Current Status

书城功能 + 9 项名著扩展功能全部实现（数据库 v78），等待编译验证。

## Completed Items

- 2026-05-05 完成书城功能全部代码实现（16个新文件 + 9个修改文件）
- 2026-05-05 创建 BookStoreSource 实体和 DAO，数据库从 v75 迁移到 v76
- 2026-05-05 实现 BookStoreAdapter 接口体系：OpdsAdapter（OPDS 协议）和 WebApiAdapter（REST API）
- 2026-05-05 添加预置书城来源：Open Library（API）和 Project Gutenberg（OPDS）
- 2026-05-05 实现书城 UI：BookStoreFragment（主页）、StoreBookDetailActivity（详情+下载）、StoreSourceActivity（来源管理）
- 2026-05-05 集成到底部导航：修改 MainActivity、main_bnv.xml、AppConfig
- 2026-05-05 Phase 1: 阅读数据统计增强 — BarChartView 自绘柱状图 + ReadRecordDao.getDailyStats() 按日聚合查询
- 2026-05-05 Phase 2: 笔记导出增强 — ObsidianExporter + NotionExporter，bookmark.xml 新增菜单项
- 2026-05-05 Phase 3: TTS 角色区分 — TTSReadAloudService 对话检测（引号标记）→ 语速+10%
- 2026-05-05 Phase 4: 名著推荐系统 — BookRecommender 同作者/关键词搜索 + StoreBookDetailActivity 横向推荐列表
- 2026-05-05 Phase 5: 名著导读/注释层 — BookAnnotation 实体 + DAO + AppDatabase v77 注册（UI 待实现）
- 2026-05-05 Phase 6: 多版本对比 — StoreBookDetailViewModel.searchOtherVersions() 跨源搜索 + 其他版本 Tab
- 2026-05-05 Phase 7: 书源质量筛选 — BookSource.qualityScore + CheckSourceService.calculateQualityScore() 评分算法
- 2026-05-05 Phase 8: 离线缓存优化 — CacheBook.smartCache() 智能预缓存（当前±10章优先）+ autoPreCache 配置
- 2026-05-05 Phase 9: 开放书源市场 — BookStoreViewModel.importCommunitySources() 从 GitHub 仓库导入

## In Progress

- 编译验证：当前环境未配置 JAVA_HOME，需在 Android Studio 中运行 assembleDebug
- Phase 5 UI：注释弹窗（AnnotationDialog）和 ContentTextView 长按集成需要深入修改阅读器核心代码

## Task List

1. **编译验证** — Android Studio assembleDebug，检查 v76→v78 迁移是否成功（复杂度：低）
2. **Phase 5 UI** — AnnotationDialog 注释弹窗 + ContentTextView 长按检测（复杂度：高）
3. **Notion 配置 UI** — 设置页添加 Token/Database ID 输入框（复杂度：低）
4. **社区书源仓库** — 创建 GitHub 仓库存放 community-sources.json（复杂度：中）
5. **书城来源编辑** — StoreSourceActivity 编辑功能标记为 TODO（复杂度：中）

## Key Decision Log

- 2026-05-05 决定新增独立的"书城"标签而非扩展"发现"标签 → 原因：书城来源（OPDS/API）与网络小说书源本质不同
- 2026-05-05 决定使用 BookStoreSource 实体而非复用 BookSource → 原因：字段结构差异大
- 2026-05-05 决定预置 Open Library 和 Gutenberg → 原因：免费合法来源，协议标准化
- 2026-05-05 决定下载后走 LocalBook.importFile() 流程 → 原因：复用已有导入逻辑
- 2026-05-05 决定 TTS 角色区分使用动态 setSpeechRate() 而非多引擎 → 原因：最小化改动，利用已有 API
- 2026-05-05 决定注释层使用独立 BookAnnotation 表而非扩展 Bookmark → 原因：字段差异大（startPos/endPos/type），且需支持预置数据
- 2026-05-05 决定书源质量评分在 CheckSourceService 校验时计算 → 原因：复用已有校验流程，无需额外网络请求
- 2026-05-05 决定书源市场简化为从 GitHub JSON 导入 → 原因：避免搭建后端，利用已有导入逻辑

## Technical Notes

- 数据库迁移：v75→v76（BookStoreSource），v76→v77（BookAnnotation），v77→v78（BookSource.qualityScore），均使用 AutoMigration
- BarChartView 使用 Canvas 自绘，不引入第三方图表库
- BookRecommender 搜索策略：同作者优先 → 书名关键词次之，跨所有启用的书城来源
- smartCache 逻辑：先缓存当前章节±10章，5秒后启动全书缓存
- 质量评分公式：响应时间(30%) + 内容完整度(40%) + 无错误(30%)，0-100分
- 底部导航 realPositions 数组是动态的，取决于 showDiscovery/showBookStore/showRss 开关状态
- strings.xml 默认文件（values/）包含中文内容，不是纯英文

## Change Log

- 2026-05-05 初始创建，记录书城功能实现全过程
- 2026-05-05 更新：完成 9 项名著扩展功能，数据库升级到 v78
