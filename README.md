# schlen-agent

Schlen Terminal 的 Agent 核心、插件接口与 Shizuku 桥接库。

## 模块

| 模块 | 职责 |
|---|---|
| `agent-core` | Agent 包模型、引擎能力与提示词钩子 |
| `plugin-api` | 插件能力与接口定义 |
| `plugin-host` | 插件加载宿主 |
| `shizuku-bridge` | Shizuku 能力桥接 |

## 构建

需要将 `schlen-runtime-api` 放在同级目录（Gradle composite `includeBuild("../schlen-runtime-api")`）。

```powershell
.\gradlew.bat :agent-core:compileDebugKotlin :plugin-api:compileDebugKotlin :plugin-host:compileDebugKotlin :shizuku-bridge:compileDebugKotlin --offline --console=plain
```

## 许可证

首方代码采用 Apache-2.0，详见 `LICENSE`、`REUSE.toml` 与 `THIRD_PARTY_NOTICES.md`。
