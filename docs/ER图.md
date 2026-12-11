# 墨衡系统 ER 设计

```mermaid
erDiagram
    SYS_USER ||--o{ SYS_USER_ROLE : "分配"
    SYS_ROLE ||--o{ SYS_USER_ROLE : "拥有"
    SYS_ROLE ||--o{ SYS_ROLE_MENU : "授权"
    SYS_MENU ||--o{ SYS_ROLE_MENU : "被授予"
    SYS_USER ||--o{ RESEARCH_PROJECT : "负责"
    RESEARCH_PROJECT ||--o{ PAPER : "产出"
    SYS_USER ||--o{ OPERATION_LOG : "操作"

    SYS_USER {
        bigint id PK
        varchar username UK
        varchar password
        varchar real_name
        tinyint status
        datetime create_time
    }
    SYS_ROLE {
        bigint id PK
        varchar role_code UK
        varchar role_name
        tinyint status
    }
    SYS_MENU {
        bigint id PK
        bigint parent_id
        varchar name
        varchar type
        varchar path
        varchar permission
    }
    SYS_USER_ROLE {
        bigint user_id PK,FK
        bigint role_id PK,FK
    }
    SYS_ROLE_MENU {
        bigint role_id PK,FK
        bigint menu_id PK,FK
    }
    RESEARCH_PROJECT {
        varchar project_id PK
        varchar project_name
        varchar category
        bigint leader_id FK
        date start_date
        date end_date
        decimal budget
        varchar status
        varchar attachment
        datetime create_time
    }
    PAPER {
        bigint paper_id PK
        varchar title
        varchar authors
        varchar journal
        int publication_year
        varchar doi
        varchar project_id FK
        varchar file_url
        boolean is_representative
        datetime create_time
    }
    OPERATION_LOG {
        bigint id PK
        bigint user_id FK
        varchar username
        varchar module
        varchar operation
        varchar target_id
        datetime create_time
    }
```

## 关系说明

- 用户与角色、角色与菜单均为多对多，通过独立关系表实现，满足第三范式。
- 一个用户可以负责多个科研项目。
- 一个科研项目可以产生多篇论文，`paper.project_id` 允许为空。
- 操作日志保存用户名快照，避免用户资料变化影响历史记录阅读。
- 项目附件和论文 PDF 保存在文件目录，数据库只保存路径和元数据。
