# 图书管理系统 - 项目设计文档

## 系统架构

```mermaid
flowchart TD
    A[用户浏览器] -->|HTTP 8081| B[Nginx / Vue3 SPA]
    B -->|/api 代理| C[Spring Boot 后端]
    C -->|JDBC| D[(SQLite 数据库)]
    C -->|JWT| E[认证鉴权]
    C -->|AOP| F[操作日志]
```

## ER 图

```mermaid
erDiagram
    users {
        INTEGER id PK
        TEXT username UK
        TEXT password
        TEXT nickname
        TEXT role
        INTEGER status
        TEXT created_at
        TEXT updated_at
    }
    categories {
        INTEGER id PK
        TEXT name UK
        TEXT description
        INTEGER sort_order
        TEXT created_at
    }
    books {
        INTEGER id PK
        TEXT title
        TEXT author
        TEXT isbn
        TEXT publisher
        INTEGER category_id FK
        INTEGER total_stock
        INTEGER available_stock
        TEXT description
        TEXT cover_url
        TEXT created_at
        TEXT updated_at
    }
    borrow_records {
        INTEGER id PK
        INTEGER user_id FK
        INTEGER book_id FK
        TEXT borrow_date
        TEXT due_date
        TEXT return_date
        TEXT status
        TEXT created_at
    }
    operation_logs {
        INTEGER id PK
        INTEGER user_id
        TEXT username
        TEXT operation
        TEXT method
        TEXT params
        TEXT ip
        TEXT created_at
    }

    users ||--o{ borrow_records : "借阅"
    books ||--o{ borrow_records : "被借阅"
    categories ||--o{ books : "包含"
```

## 接口清单

### AuthController `/api/auth`
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /login | 用户登录 |
| POST | /register | 用户注册 |
| GET  | /info | 获取当前用户信息 |

### BookController `/api/books`
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | / | 分页查询图书 |
| GET  | /{id} | 图书详情 |
| GET  | /options | 图书下拉选项 |
| POST | / | 新增图书 |
| PUT  | /{id} | 更新图书 |
| DELETE | /{id} | 删除图书 |

### CategoryController `/api/categories`
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | / | 查询所有分类 |
| POST | / | 新增分类 |
| PUT  | /{id} | 更新分类 |
| DELETE | /{id} | 删除分类 |

### BorrowController `/api/borrows`
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | / | 分页查询借阅记录 |
| POST | / | 新增借阅 |
| PUT  | /{id}/return | 归还图书 |

### UserController `/api/users`
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | / | 分页查询用户 |
| GET  | /options | 用户下拉选项 |
| PUT  | /{id} | 更新用户 |
| DELETE | /{id} | 删除用户 |

### DashboardController `/api/dashboard`
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /stats | 统计概览 |

### OperationLogController `/api/logs`
| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | / | 分页查询操作日志 |

## UI/UX 规范

| 项目 | 规范 |
|------|------|
| 主色调 | #5C6BC0 (靛蓝) |
| 成功色 | #66BB6A |
| 警告色 | #FFA726 |
| 危险色 | #EF5350 |
| 背景色 | #F0F2F5 |
| 侧边栏 | #304156 |
| 卡片圆角 | 8px |
| 卡片阴影 | 0 2px 12px rgba(0,0,0,0.08) |
| 间距基准 | 8px / 16px / 24px |
| 正文字号 | 14px |
| 标题字号 | 16px / 20px |
| 字体 | -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei" |
