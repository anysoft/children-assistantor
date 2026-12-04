# 私有 PDF / HTML / JSON

GET /api/v1/reports/{id}/pdf、/html、/json 每次重新鉴权并过滤章节，下载响应 attachment、no-store、nosniff；HTML 同时使用 sandbox CSP。所有动态文本转义，无外部资源抓取，不允许用户传入 HTML 执行。

PDFBox 3.0.8 在服务端输出 A4 中文报告，嵌入 Noto Sans SC Regular（OFL）。固定官方提交、校验值与字体生成方法见 src/main/resources/fonts/README.md。支持自动换行、多页页码、儿童名/周期页眉、事实行与依赖说明。无诊断生成；JSON 保留更完整结构化事实。最多 500 页，导出受既有 FileStorage 大小限制，超限明确失败而非截断。

文件通过既有 FileStorage 私有键保存，缓存按报告 id、格式和当前允许章节指纹隔离。不返回磁盘路径或公开 URL；报告软删除后立即不可下载，延迟清理文件。没有匿名分享。

ReportPdfRendererTest 校验中文抽取、多页、末条记录和 HTML 转义，并生成 target/report-chinese-qa.pdf 与首末页 PNG。浏览器测试实际下载 PDF，验证未认证请求 401。
