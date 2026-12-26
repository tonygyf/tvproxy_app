# TV Proxy 项目约定

- 开始修改前阅读 `.trae/`、README 和相关调用链。依赖和 Android Studio 开发环境已可用，不因猜测升级或重建环境。
- 项目技能在 `.agents/skills/`：编码默认阅读并使用 `ponytail/SKILL.md` 和 `avoid-overkill/SKILL.md`。需要澄清产品决策时使用 `grill-me`（入口指向 `grilling`）；代码或文档可以回答的问题自行查明。用户已明确的要求直接实施，不重复访谈或确认。
- 面向小米 Android TV，遥控器 D-pad 优先。主要动作应容易到达，焦点清晰，节点切换后保留焦点；网络详情展开后仅内部滚动，返回键先收起详情。
- 不使用 VpnService。本应用依赖 WRITE_SECURE_SETTINGS 和全局 HTTP 代理。断开必须让系统真正更新代理，再关闭本地监听；不能把设置表清空等同于其他 App 已恢复。
- 启停操作必须串行；启动过程中收到断开不能再次写回代理。异常退出、重新进入和开机路径需处理本应用残留代理，不能擅自清除其他代理。
- 只添加有实际问题依据的校验、回退、重试或抽象。优先修共享逻辑，避免扩大改动；不通过杀桌面、杀其他 App 或重启网络掩盖问题。
- 默认通过源码、构建及针对性测试验证。仅在必要时获取一次有明确目的的日志，不反复运行 logcat 或散落的诊断命令；不得输出订阅令牌。
- 说明实际验证范围，设备未连接时不能声称已验证小米桌面恢复。

技能来源：
- https://github.com/DietrichGebert/ponytail/tree/main/skills/ponytail
- https://github.com/6Kmfi6HP/avoid-overkill/tree/main/skills/avoid-overkill
- https://github.com/mattpocock/skills/tree/main/skills/productivity/grill-me
- https://github.com/mattpocock/skills/tree/main/skills/productivity/grilling

- 提交前启用 repo 自带的 Git hook： git config core.hooksPath .githooks 。修改 UI 时用模拟节点更新对应 README 截图，版本变更同步中英文 README 和发行说明；发布后立即同步公开 Release 链接和发行台账。详见 docs/README_MAINTENANCE.md。
