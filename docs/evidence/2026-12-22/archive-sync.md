# 档案同步和客户端配置 · 26.3 Fabric

2026-12-22 21:22 北京时间，平台目录离线运行 ./gradlew.bat --offline "-PatomlibMavenRepo=../../build/atomlib-0.11.2-maven" build hvGlTest，退出 0；XML 共 72 项，失败、错误、跳过均为 0。候选包 SHA256 F11A02B4377C27DC28FD2090251007D1E7F4BA8F4C5DC942F36E7275AF35552F。

tools/qa/instance.ps1，HV_QA_ARCHIVE=1，26.3-Fabric 隔离世界，JDK 25，Fabric API、AtomLib 0.11.2。PowerShell 5 在内存适配启动脚本，限制 4 核并预触栈。以下编号对应本机 build/instanceqa 下的运行目录。

- 旧包 2C8DBC70，6a9f2ede81554ff1bf65ee8674552f4d：只读空档案触发 AccessDeniedException，原件不变，但 server=1 client=1，断言 unsaved awards sent 失败。
- 中间运行 bd826ec5 因未操作重连验证框关闭，8f513ff1 同帧连续点击未关闭暂停界面，retry awards 失败。修正探针后使用同一候选包。
- 21:25–21:26，3ae6766bd589494e9e063adc6be6cbe9：通过 TrustPanel.record 结算，保留写入失败日志和内存解锁，原件字节不变。失败后和切到新世界均为 server=0 client=0。重连原世界仍未同步，点击未保存重试，磁盘重读已解锁，retry server=1 client=1。确认清除后内存和磁盘已清空该项，服务端计数 0，客户端对应节点消失。complete=true，exitCode=0。
- 同轮用历史统计 41 验证旧配置回读，新配置写 42 后优先读取；只读写 43 失败，仍读 42，无 hv-*.tmp 残留。移出测试注入的旧文件后 config 仅有 human-verification-client.json。

独立静态复核未见新增阻断项。未实测远端服务器、旧联机档案与欢迎标记；未保存缓存仍按路径区分，同一进程删除并重建同路径世界可能复用旧记录。
