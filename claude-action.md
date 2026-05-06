# Claude Action Memory

## Action Log

### 2026-05-05 Session #1 — 书城功能实现

**Goal**: 为 Legado 阅读器添加"书城"功能，支持从合法来源（OPDS/API）发现和下载名著/正经书籍

**Actions**:
1. [探索] 通读项目结构、数据模型（Book/BookSource/RssSource）、DAO、UI 架构 → 理解了完整的代码结构
2. [规划] 设计书城功能方案并通过用户审批 → 确定了 BookStoreSource 实体 + 适配器体系 + 独立 Tab 的方案
3. [创建] BookStoreSource 实体（data/entities/BookStoreSource.kt）→ 定义了 sourceType（OPDS=0, WebAPI=1）、opdsUrl、searchUrl 等字段
4. [创建] BookStoreSourceDao（data/dao/BookStoreSourceDao.kt）→ 标准 CRUD + flow 查询
5. [修改] AppDatabase.kt → 版本 75→76，注册新实体和 DAO，添加 AutoMigration
6. [创建] StoreBook.kt DTO 和 BookStoreAdapter 接口 → 定义了 search/browse/getDetail/getDownloadUrl 方法
7. [创建] OpdsAdapter.kt → 使用 XmlPullParser 解析 OPDS Atom XML，支持 entry/link/enclosure 标签
8. [创建] WebApiAdapter.kt → 适配 Open Library Search API，通过 ocaid 构建 Internet Archive 下载链接
9. [创建] BookStoreManager.kt → 统一管理适配器创建和来源操作
10. [创建] bookStoreSources.json 预置来源 → Open Library（API）、Gutenberg（OPDS）
11. [修改] DefaultData.kt + LocalConfig.kt → 添加预置来源导入逻辑和版本检查
12. [创建] 5 个布局文件 → fragment_book_store.xml、item_store_book.xml、activity_store_book_detail.xml 等
13. [创建] BookStoreFragment + BookStoreViewModel + StoreBookAdapter → 书城主页，Tab 切换来源，搜索，书籍列表
14. [创建] StoreBookDetailActivity + ViewModel → 详情页展示 + 下载功能
15. [创建] StoreSourceActivity + ViewModel + Adapter → 来源管理（列表、启用/禁用、删除、添加）
16. [修改] main_bnv.xml → 新增 menu_book_store 菜单项
17. [修改] MainActivity.kt → 添加 idBookStore=4，更新 realPositions、onNavigationItemSelected、upBottomMenu、TabFragmentPageAdapter
18. [修改] PreferKey.kt + AppConfig.kt → 添加 showBookStore 配置
19. [修改] AndroidManifest.xml → 注册 StoreSourceActivity 和 StoreBookDetailActivity
20. [修改] strings.xml → 添加 20+ 条书城相关字符串
21. [修复] 移除布局中不存在的 bg_cover_default 引用 → 改为无背景
22. [修复] 修复 ic_delete 引用 → 改为 ic_outline_delete
23. [修复] 修复 ic_search_black_24dp 引用 → 改为 ic_search
24. [修复] 清理 StoreBookDetailViewModel 中未使用的 Uri 和 Menu 导入

**Problems Encountered**:
- Explore 子智能体因 API 模型错误（不支持 claude-haiku-4-5-20251001）无法启动 → 改为手动用 Glob/Grep/Read 工具直接探索
- 编译验证失败：JAVA_HOME 未配置 → 环境问题，非代码问题，标记为待在 Android Studio 中验证

**Carry-over Items**:
- 编译验证：需要在 Android Studio 中运行 assembleDebug
- 运行时测试：需要设备/模拟器测试完整流程
- StoreSourceActivity 编辑功能：标记为 TODO，仅显示 toast
- 设置页面：showBookStore 开关尚未添加到设置 UI

---

### 2026-05-05 Session #2 — 名著功能扩展（9 Phase）

**Goal**: 围绕名著功能扩展 9 项特性：推荐、导读注释、多版本对比、阅读统计、笔记导出、TTS 优化、书源质量筛选、离线缓存、书源市场

**Actions**:
1. [探索] 搜索现有功能实现：ReadRecord/TTS/ExportBook/CacheManager/Bookmark/BookSource → 发现大部分功能有基础实现，需增强
2. [规划] 设计 9 Phase 实施计划并通过用户审批 → 按"高价值+低成本"优先级排序
3. [Phase 1] 阅读数据统计增强：
   - [创建] DailyReadStat 数据类 → 按日聚合 DTO
   - [修改] ReadRecordDao → 新增 getDailyStats(startTime) SQL 查询
   - [创建] BarChartView → Canvas 自绘柱状图，不引入第三方库
   - [修改] activity_read_record.xml → 顶部添加图表区域
   - [修改] ReadRecordActivity → initChart() 加载近7天数据并补全空日期
4. [Phase 2] 笔记导出增强：
   - [创建] ObsidianExporter → SAF 选择目录，按书名分组写入 .md 文件
   - [创建] NotionExporter → Notion API 创建 page + blocks，需 Token + Database ID
   - [修改] AllBookmarkViewModel → 新增 exportToObsidian() 和 exportToNotion()
   - [修改] AllBookmarkActivity → 菜单处理新增两种导出
   - [修改] bookmark.xml → 新增两个菜单项
   - [修改] PreferKey/AppConfig → notionToken, notionDatabaseId 配置
5. [Phase 3] TTS 角色区分：
   - [修改] PreferKey → 新增 ttsCharacterSwitch
   - [修改] AppConfig → 新增 ttsCharacterSwitch 属性
   - [修改] TTSReadAloudService.play() → 检测对话引号（""「」''）→ 语速+10%
6. [Phase 4] 名著推荐系统：
   - [创建] BookRecommender → 同作者优先 → 书名关键词次之，跨所有启用来源
   - [修改] activity_store_book_detail.xml → 底部添加推荐区域（横向 RecyclerView）
   - [修改] StoreBookDetailActivity → loadRecommendations() + onItemClick 跳转
   - [修改] strings.xml → 新增 related_recommend 字符串
7. [Phase 5] 名著导读/注释层（数据层）：
   - [创建] BookAnnotation 实体 → bookUrl/chapterIndex/startPos/endPos/annotation/type
   - [创建] BookAnnotationDao → getByChapter/getByPosition/getByBook/insert/delete
   - [修改] AppDatabase → v76→v77，注册 BookAnnotation，AutoMigration
8. [Phase 6] 多版本对比：
   - [修改] StoreBookDetailViewModel → searchOtherVersions() 跨源搜索同名书籍
   - [修改] activity_store_book_detail.xml → 新增"其他版本"区域
   - [修改] StoreBookDetailActivity → loadOtherVersions() + 版本列表
   - [修改] strings.xml → 新增 other_versions 字符串
9. [Phase 7] 书源质量筛选：
   - [修改] BookSource → 新增 qualityScore: Int 字段（0-100）
   - [修改] AppDatabase → v77→v78，AutoMigration
   - [修改] CheckSourceService → checkSource() 末尾调用 calculateQualityScore()
   - [新增] calculateQualityScore() → 响应时间(30%) + 内容完整度(40%) + 无错误(30%)
10. [Phase 8] 离线缓存优化：
    - [修改] CacheBook → smartCache() 方法：当前±10章优先，5秒后启动全书缓存
    - [修改] PreferKey/AppConfig → autoPreCache 开关
11. [Phase 9] 开放书源市场（简化版）：
    - [修改] main_book_store.xml → 新增菜单项 menu_store_market
    - [修改] BookStoreFragment → showSourceMarketDialog() 确认导入
    - [修改] BookStoreViewModel → importCommunitySources() 从 GitHub JSON 导入
    - [修改] strings.xml → source_market, import_community_sources

**Problems Encountered**:
- Explore 子智能体仍然因 API 模型错误失败 → 继续使用手动 Glob/Grep/Read
- BookRecommender 初始引用了不存在的 BookStoreAdapterFactory → 改为使用 BookStoreManager.createAdapter()

**Carry-over Items**:
- Phase 5 UI：AnnotationDialog 注释弹窗 + ContentTextView 长按集成（需要深入修改阅读器核心）
- Notion 配置 UI：设置页需添加 Token/Database ID 输入框
- 社区书源仓库：需创建 GitHub 仓库存放 community-sources.json
- 编译验证：需在 Android Studio 中运行 assembleDebug

---

## Error Archive

### 2026-05-05 Error: 布局引用不存在的 drawable

- **What was done**: 在 item_store_book.xml 和 activity_store_book_detail.xml 中引用了 `@drawable/bg_cover_default`
- **What went wrong**: 编译时会报错，因为该 drawable 不存在
- **Root cause**: 参考了其他布局的写法但没验证 drawable 是否存在
- **How it was fixed**: 移除了 android:background 属性引用
- **Lesson**: 引用 drawable 前先用 Glob 确认文件存在

### 2026-05-05 Error: 菜单图标引用错误

- **What was done**: 在 menu 文件中引用了 `@drawable/ic_search_black_24dp` 和 `@drawable/ic_delete`
- **What went wrong**: 这两个 drawable 不存在
- **Root cause**: 假设了标准 Material icon 命名，实际项目使用自定义命名
- **How it was fixed**: 改为 `ic_search` 和 `ic_outline_delete`
- **Lesson**: 引用资源前先搜索项目中实际存在的资源名

### 2026-05-05 Error: 引用不存在的 BookStoreAdapterFactory

- **What was done**: BookRecommender 中引用了 `BookStoreAdapterFactory.create(source)`
- **What went wrong**: 该类不存在
- **Root cause**: 假设了工厂类模式，实际项目使用 BookStoreManager.createAdapter()
- **How it was fixed**: 改为 `BookStoreManager.createAdapter(source)`
- **Lesson**: 新建文件引用其他类前先 grep 确认类名存在

---

## Operation Pattern Notes

| Pattern | Description | Recommendation |
|---------|-------------|----------------|
| 高效 | 先读现有类似代码（如 RssFragment/RssViewModel）再写新代码 | 保持，减少风格不一致 |
| 高效 | 并行创建独立文件（如多个 DTO/Adapter） | 保持，提高效率 |
| 高效 | 先搜索现有功能再决定是否新建 → 大部分功能有基础实现 | 保持，避免重复造轮子 |
| 低效 | 先写布局再检查 drawable 是否存在 | 改为先检查再写 |
| 注意 | strings.xml 的 values/ 目录实际包含中文 | 不要假设 values/ 是英文 |
| 注意 | Explore 子智能体可能因 API 模型错误失败 | 准备手动 Glob/Grep/Read 方案 |
