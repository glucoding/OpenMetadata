# 主数据发现与分类分级

本仓库 OpenMetadata 2.0 的一部分。识别、定级、主数据发现和写回计划在这里，目录、标签和术语仍由平台保存。

界面默认简体中文，见 `openmetadata-ui` 的 `i18nextUtil.ts`。分级矩阵在 `rules/matrix.yaml`，`confirmed` 为 false，确认前不把级别写入生产目录。

```bash
py -3 -m unittest discover -s tests -v
```
