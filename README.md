# 图书管理系统

基于 Spring Boot 3 + Vue 3 的全栈图书管理系统，提供图书管理、借阅管理、用户管理等功能，前后端分离架构，开箱即用。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2.5 + MyBatis-Plus 3.5.5 |
| 数据库 | SQLite（内嵌，零配置） |
| 认证鉴权 | JWT（jjwt 0.12.5） |
| 前端框架 | Vue 3.4 + Vite 5 |
| UI 组件库 | Element Plus 2.6 |
| 状态管理 | Pinia 2.1 |
| HTTP 客户端 | Axios 1.6 |
| 容器化 | Docker + Docker Compose |

## 功能模块

- 用户登录 / 注册（JWT 认证）
- 首页统计仪表盘
- 图书管理（增删改查、分页搜索）
- 分类管理（增删改查）
- 借阅管理（借阅、归还、续借）
- 用户管理（增删改查、状态控制）
- 操作日志（AOP 自动记录）

## 快速启动

**方式一：Docker Compose（推荐）**

```bash
docker-compose up -d --build

# 前端管理后台：http://localhost:8081
# 后端 API：http://localhost:8080
```

**方式二：本地开发**

```bash
# 后端（需 Java 17+、Maven）
cd backend
mvn spring-boot:run

# 前端（需 Node 18+）
cd frontend-admin
npm install
npm run dev
# 浏览器访问 http://localhost:5173，API 通过 Vite 代理到后端
```

首次运行后端时会自动创建 `backend/data/library.db` 并执行建表脚本，同时初始化管理员账号与默认分类。

## 测试账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | admin123 | 管理员（全部权限） |

## 服务说明

| 服务 | 说明 | 端口 |
|------|------|------|
| frontend-admin | Vue3 管理后台（Nginx 静态托管 + 反向代理 /api） | 8081 |
| backend | Spring Boot REST API | 8080（Docker）/ 9091（本地） |

数据库为内嵌 SQLite，数据文件位于 Docker 卷 `library-data` 或本地 `backend/data/library.db`，无需额外安装数据库。


## API 接口

| 模块 | 路径前缀 | 主要功能 |
|------|----------|----------|
| 认证 | `/api/auth` | 登录、注册、获取用户信息 |
| 图书 | `/api/books` | 图书 CRUD、分页查询、下拉选项 |
| 分类 | `/api/categories` | 分类 CRUD |
| 借阅 | `/api/borrows` | 借阅、归还、续借、分页查询 |
| 用户 | `/api/users` | 用户 CRUD、下拉选项 |
| 仪表盘 | `/api/dashboard` | 统计概览 |
| 日志 | `/api/logs` | 操作日志分页查询 |

## 项目结构

```
├── README.md                          # 项目说明
├── docker-compose.yml                 # Docker 编排配置
├── docs/
│   └── project_design.md              # 详细设计文档（架构图、ER 图、接口清单）
│
├── backend/                           # 后端 Spring Boot 项目
│   ├── Dockerfile
│   ├── pom.xml
│   ├── data/
│   │   └── library.db                 # SQLite 数据库文件（自动生成）
│   └── src/main/
│       ├── java/com/library/
│       │   ├── LibraryApplication.java        # 启动类
│       │   ├── aspect/
│       │   │   └── OperationLogAspect.java    # 操作日志 AOP 切面
│       │   ├── common/
│       │   │   └── Result.java                # 统一响应封装
│       │   ├── config/
│       │   │   ├── DataInitializer.java       # 数据初始化（管理员、默认分类）
│       │   │   ├── MybatisPlusConfig.java     # MyBatis-Plus 配置
│       │   │   ├── MyMetaObjectHandler.java   # 自动填充处理器
│       │   │   └── WebConfig.java             # Web 跨域配置
│       │   ├── controller/
│       │   │   ├── AuthController.java        # 认证接口
│       │   │   ├── BookController.java        # 图书接口
│       │   │   ├── BorrowController.java      # 借阅接口
│       │   │   ├── CategoryController.java    # 分类接口
│       │   │   ├── DashboardController.java   # 仪表盘接口
│       │   │   ├── OperationLogController.java # 日志接口
│       │   │   └── UserController.java        # 用户接口
│       │   ├── dto/
│       │   │   ├── BorrowRequest.java         # 借阅请求 DTO
│       │   │   ├── LoginRequest.java          # 登录请求 DTO
│       │   │   └── RenewRequest.java          # 续借请求 DTO
│       │   ├── entity/
│       │   │   ├── Book.java                  # 图书实体
│       │   │   ├── BorrowRecord.java          # 借阅记录实体
│       │   │   ├── Category.java              # 分类实体
│       │   │   ├── OperationLog.java          # 操作日志实体
│       │   │   └── User.java                  # 用户实体
│       │   ├── exception/
│       │   │   ├── BusinessException.java     # 业务异常
│       │   │   └── GlobalExceptionHandler.java # 全局异常处理
│       │   ├── mapper/
│       │   │   ├── BookMapper.java            # 图书 Mapper
│       │   │   ├── BorrowRecordMapper.java    # 借阅记录 Mapper
│       │   │   ├── CategoryMapper.java        # 分类 Mapper
│       │   │   ├── OperationLogMapper.java    # 操作日志 Mapper
│       │   │   └── UserMapper.java            # 用户 Mapper
│       │   ├── security/
│       │   │   ├── JwtFilter.java             # JWT 过滤器
│       │   │   ├── JwtUtil.java               # JWT 工具类
│       │   │   └── UserContext.java           # 用户上下文（ThreadLocal）
│       │   └── service/
│       │       ├── BookService.java           # 图书业务逻辑
│       │       ├── BorrowService.java         # 借阅业务逻辑
│       │       ├── CategoryService.java       # 分类业务逻辑
│       │       ├── OperationLogService.java   # 操作日志业务逻辑
│       │       └── UserService.java           # 用户业务逻辑
│       └── resources/
│           ├── application.yml                # 应用配置
│           └── schema.sql                     # 建表脚本
│
└── frontend-admin/                    # 前端 Vue3 管理后台
    ├── Dockerfile
    ├── nginx.conf                     # Nginx 配置（静态托管 + API 反向代理）
    ├── package.json
    ├── vite.config.js                 # Vite 构建配置
    ├── index.html                     # 入口 HTML
    └── src/
        ├── main.js                    # 应用入口
        ├── App.vue                    # 根组件
        ├── api/
        │   ├── request.js             # Axios 封装（拦截器、Token 注入）
        │   ├── auth.js                # 认证 API
        │   ├── book.js                # 图书 API
        │   ├── borrow.js              # 借阅 API
        │   ├── category.js            # 分类 API
        │   ├── dashboard.js           # 仪表盘 API
        │   ├── log.js                 # 日志 API
        │   └── user.js                # 用户 API
        ├── router/
        │   └── index.js               # 路由配置
        ├── store/
        │   └── user.js                # 用户状态管理（Pinia）
        ├── styles/
        │   └── global.scss            # 全局样式
        ├── utils/
        │   └── auth.js                # Token 存取工具
        └── views/
            ├── Login.vue              # 登录页
            ├── Layout.vue             # 主布局（侧边栏 + 顶栏）
            ├── Dashboard.vue          # 首页仪表盘
            ├── BookList.vue           # 图书管理
            ├── CategoryList.vue       # 分类管理
            ├── BorrowList.vue         # 借阅管理
            ├── UserList.vue           # 用户管理
            └── LogList.vue            # 操作日志
```

详细设计文档见 [`docs/project_design.md`](docs/project_design.md)（系统架构图、ER 图、完整接口清单、UI/UX 规范）。

## 题目内容
图书管理系统springboot+mvc+sqlite,前端后端都写，增删改查功能