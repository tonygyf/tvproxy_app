# README maintenance / README 维护

Install the repository-local hook after cloning / 克隆后启用一次:

~~~sh
git config core.hooksPath .githooks
~~~

The pre-commit hook checks the **staged** changes before every commit:

- Both READMEs must match the source versionName and versionCode in app/build.gradle.kts.
- Both READMEs must describe the same published Release and include the matching four ABI APK download links.
- Latest warm, light and purple screenshots must exist in the index.
- If UI source/resources change, stage a refreshed relevant screenshot. If a reviewed code change has no visible change, use TVP_DOCS_REVIEWED=1 for that one commit; this bypasses only the screenshot-refresh check.
- If the application version changes, stage a changelog or release-note update.

/版本、下载链接、截图、更新日志均检查暂存区。只有可覆核的无视觉变化修改才单次跳过截图检查；不要自动跳过。

Use the stable preview paths: docs/evidence/latest-tv-dashboard.png, latest-tv-light.png and latest-tv-violet.png. Use isolated emulator/mock nodes, not real subscription or IP information. Historical dated evidence stays unchanged.

The pre-push hook also compares the README release marker in the main branch/tag being pushed with the newest remote version tag and warns about a possible stale release. It does not block a push solely on a tag mismatch, because Git tags are not necessarily published releases.

A Git hook cannot take screenshots, determine whether a visual change is intentional, or observe a GitHub web/CLI release without a local commit. After publishing a new Release, update both READMEs' published-release markers, links and badges, refresh the release ledger, then commit. The source-version marker and public release marker may legitimately differ while developing a future version. The hook validates local consistency without internet access or APK builds.

Manual check / 手动检查 (Git Bash):

~~~sh
sh .githooks/pre-commit
~~~

PowerShell one-commit exception after reviewing no visual change:

~~~powershell
$env:TVP_DOCS_REVIEWED = '1'
git commit -m "Internal UI refactor; visual preview reviewed unchanged"
Remove-Item Env:TVP_DOCS_REVIEWED
~~~
