# 源码与本地资料边界

本仓库只维护一份 **Create: Powered Smelting** 开发源码，按 [MIT 许可证](LICENSE) 授权。原 `opensource/` 是重复副本，已合并回仓库根目录，不再单独维护。

## 随项目提交的内容

- `src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/`：本模组 Java 源码。
- `src/main/resources/`：本模组资源、数据包、语言文件与 Ponder 结构。
- `build.gradle`、`settings.gradle`、`gradle.properties`、`gradle/`、`gradlew`、`gradlew.bat`：构建配置与 Gradle Wrapper。
- `examples/`：KubeJS 示例。
- `models/casting_table.bbmodel`、`models/preview_casting_table.png`：本项目铸型台模型源文件与预览。
- `tools/`：本项目资源生成与校验脚本。
- `docs/assets/` 存放中英文 README 的四个按钮 SVG。
- [整合包与开发指南](docs/technical.zh-CN.md)及其[英文版](docs/technical.en.md)记录了配方、配置、兼容性和构建方法。
- `README.md`、`README.en.md`、`SOURCE.md`、`LICENSE`、`NOTICE`、`.gitignore`：项目说明、许可证、版权与提交边界。

上述目录用于本项目内容，不应放入第三方源码、jar 或含第三方内嵌资源的模型。

## 仅保留在本机的内容

`local-only/` 仅在本机保留，不随 Git 提交、源码包或模组 jar 发布；其中第三方内容遵循原许可证：

- `local-only/models/powered_crucible.bbmodel`、`powered_crucible_icon.bbmodel`：包含 Create 轴材质的模型工程。
- `local-only/models/review-0.1.1/`：内部审阅、候选模型、导出中间产物与截图。
- `local-only/tools/`：内部模型审阅与同步脚本。
- `local-only/backups/`：历史开发文件备份。
- `local-only/ide/`：删除重复工程时保留的独立 IDE 配置。
- `local-only/git-backups/`：改写前的完整 Git 历史备份，包含旧联署与旧资料，不得上传。

如需下载第三方源码供本地参考，放在 `local-only/dependencies/`，保留其原始许可证。第三方依赖是否允许再分发应逐项遵守其许可证；“不随本项目发布”不等于“法律上禁止发布”。

动力坩埚出货模型 JSON 仍位于 `src/main/resources/`，运行时按正常依赖引用 Create 的贴图，不内嵌这些第三方贴图。

## Gradle 依赖与缓存

NeoForge、Create、Ponder、Registrate、Flywheel、JEI、KubeJS 等依赖由 Gradle 根据 `build.gradle` 中的坐标下载，各自遵循原许可证，不作为本项目源码再发布。

Gradle 的用户缓存仍位于 `~/.gradle/`；项目内 `.gradle/`、`build/`、`run/` 和日志保持默认位置，但全部排除出 Git。`gradle/wrapper/gradle-wrapper.jar` 是构建工具引导文件，作为明确例外保留。

## 提交与发布检查

`.gitignore` 对根目录采用白名单，新建顶层目录默认不提交。确需新增公共目录时，先核对来源与许可证，再更新白名单及 `tools/check_publication.py` 中的边界测试。

提交或推送前执行：

```bash
python -I tools/check_publication.py
git status --short
git ls-files local-only opensource
```

最后一条命令应无输出。校验脚本还会检查已经被 Git 跟踪的文件，避免误以为补上 `.gitignore` 就能隐藏旧提交中的文件。不要对本地资料使用 `git add -f`。

共享源码使用 Git 跟踪文件构建归档，例如：

```bash
git archive --format=zip --output=build/poweredsmelting-source.zip HEAD
```

不要压缩整个工作目录。它包含不应分发的本地资料与依赖缓存。忽略规则也不会清除已有历史；本次历史清理前的备份只保存在本机。

## GitHub Release 发布规范

- 标签使用 `v<mod_version>`，标题使用 `Create: Powered Smelting <mod_version>`。从同一提交构建模组和归档源码。
- 手动上传的附件仅有模组 `.jar` 和项目 `-source.zip`。`LICENSE` 与 `NOTICE` 保留在仓库和源码包内，不单独上传。
- 正文只写 `## 更新内容` 和 `## SHA256SUMS`。更新内容按玩家可感知的变化逐条写清新增、改进和修复。只有兼容性或升级方式发生变化时，才把变化写入更新内容。
- 校验值使用最终两个附件的 SHA-256，每行按“64 位小写十六进制摘要、两个空格、完整文件名”排列，放入纯文本代码块。重新打包后重新计算，不上传校验文件。
- 不重复 README 中的环境要求、安装步骤、许可证和文件用途说明，不追加提交哈希、版本比较链接或自动生成的更新日志。

将两个附件放入 `build/release-<mod_version>/`，文件名分别为 `<mod_id>-<minecraft_version>-<mod_version>.jar` 和同名前缀的 `-source.zip`。每个参数填写一条实际更新，执行下列命令生成正文预览，脚本不联网、不发布。

```bash
python -I tools/release_notes.py "修复铸型台空槽时误报缺少冲压机的问题。" "支持潜行右击台面，将冲压机放在正上方两格。"
```

## 构建与校验

需要 JDK 21：

```bash
./gradlew build
python -I tools/check_casting_contract.py
python -I tools/check_multifluid_contract.py
python -I tools/check_smelting_contract.py
python -I tools/check_bbmodel.py
```

Windows 使用 `gradlew.bat build`。模组产物位于：

```text
build/libs/createpoweredsmelting-1.21.1-<version>.jar
```

模型校验默认检查公开的铸型台；本机保留私有模型资料时，还可执行 `python -I tools/check_bbmodel.py powered_crucible`。

## 许可证

本项目的原创模组与文档采用 [MIT 许可证](LICENSE)。构建时会将 `LICENSE` 和 [NOTICE](NOTICE) 放入 JAR 的 `META-INF/` 目录。第三方依赖、工具与引用资源分别遵循各自的许可证。
