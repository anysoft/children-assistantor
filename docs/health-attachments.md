# 统一私有医疗/保健附件

前置 Medical 原先没有可复用文件实现。本阶段补入共享 `medical.storage.FileStorageService` 与 LOCAL 实现，V028 只建一份 child_health_attachment 元数据；Medical Visit、Vaccination、Vision、Glasses、Dental、Tooth Event、Physical Exam 共用，不另建各域文件系统。

- POST/GET `/api/v1/children/{childId}/health-attachments?ownerType=...&ownerId=...`
- GET `/api/v1/health-attachments/{id}/download`
- DELETE `/api/v1/health-attachments/{id}`

服务逐次校验儿童权限与归属记录。API 不返回 storageKey、磁盘路径或公开 URL。下载强制 attachment、no-store、nosniff、限制性 CSP，上传/下载/删除均审计。删除元数据或主记录后无法下载；删除为逻辑删除，私有字节保留待运维制定保留/清理策略。

只允许文件头匹配的 PDF/PNG/JPEG，最多 10 MB；拒绝 HTML/SVG。文件名去除路径分隔符及控制字符，存储键为随机 UUID，拒绝路径穿越及文件符号链接。LOCAL 文件权限 0600（POSIX），不放进静态目录。**文件头校验不是防病毒或完整格式验证**；没有恶意软件扫描、OCR 或外部文件分析。

默认根目录 `data/private-health` 已加入 .gitignore。可配置 MEDICAL_STORAGE_ROOT，Docker 使用独立 health-files 卷；镜像预创建 UID 10001 所有、0700 的挂载目录，避免非 root 应用无法上传。已有卷或宿主机挂载须由运维核验 UID 10001 的写权限，新镜像不会修复已存在卷的属主。LOCAL 新文件在创建时即设 0600，新建目录 0700（POSIX），而非写入后才收紧权限。此目录必须纳入私有备份、访问控制与保留策略，禁止经 Nginx/static 直接公开。数据库与字节需配套备份。
