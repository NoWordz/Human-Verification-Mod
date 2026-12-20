# 2026-12-20 隔离复测（本地时间）

17:12 在 platforms/26.3-fabric 使用 gradlew.bat --offline -PatomlibMavenRepo=../../build/atomlib-0.11.2-maven build hvGlTest，再以相同参数运行 jar --rerun。见 [结果](checks.txt)。本轮各次使用同一 SHA-256 的 HV，Loader 0.20.1、API 0.166.2+26.3、AtomLib 0.10.0-hotfix。原始记录位于 build/instanceqa/ 下对应目录。

## 稳定性及性能

17:13–17:18，bea39b3720a3467594a3233ab8d8d7a1，tools/qa/instance.ps1 -Instance 26.3-Fabric -Candidate <开发包> -Launch -TraceCrash。见[步骤](bea3/steps.log)、[断言](bea3/failed.txt)、[采样状态](bea3/states.log)。JFR world.jfr 留在该轮 game/，抽取 17:15:05 和 17:15:12 开始的两个分段，jfr print --events jdk.ExecutionSample,jdk.NativeMethodSample --stack-depth 12 得到[同名线程 57 个样本](worker.txt)。该轮未崩溃，不能作为 133f 的异常栈。微软符号服务 jvm.dll.pdb/CFF0078D23EEF3181CD0D654F6B0D4E71 返回 404；[官方历史包](https://aka.ms/download-jdk/microsoft-jdk-debugsymbols-25.0.5.0.2-windows-x64.zip)摘要匹配，仅有 exe 工具符号。

RTX 5060 Laptop、1920×1080、32 区块。静态背景保护开启组从 FULL（除数 2、5 pass）变成 LOW_BLUR（除数 4、2 pass）。Panel.draw 计时从模糊前到绘制提交后，含 CPU 等待，不是 GPU 耗时或整帧增量；每 60 帧一窗，连续 3 窗超预算降一级。此轮未记录 rapid-trust-2 的质量档，不能认定 MERGED 是失败原因。优先对集显测冷图解码/上传与动态背景，分别记录无插桩整帧、CPU 和 GPU，不能用独显降档代替。

## GUI 缩放

-ScalePages -Instance 26.3-Fabric -Launch 加显式 API、AtomLib、HV，开启组另加 Modern UI 3.13.0.16。通过游戏选项与 resizeGui 切换；事件按面板坐标合成，非系统指针。每档切换页签，进入滑块、拖动提交并返回。下图左为[开启](409c/states.log)，右为[关闭](9791/states.log)，从上到下为 1、2、3、4、自动。实际分别 2/2/3/4/4、1/2/3/4/4。未见明显裁切。409c6066be2d4298a1b216e043da7f9d 与 9791b8b560a44108814cf607114583b2 均完成退出 0。关闭组第一次 7b12bbf5427d4a5fa646e667ccc9bc4a [异常退出](7b12/finished.json)，重试开启 -TraceCrash，不能据此比较性能或崩溃率。

![缩放对照](scales.jpg)
