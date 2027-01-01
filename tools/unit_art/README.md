# 单位像素绘制

从项目根目录运行。样机为单帧、朝上、左右镜像的一对顶置炮。源稿在 `art/lumen-kestrel/`，渲染结果在 `build/unit_art/lumen-kestrel/`。默认不入包。

## 日常使用

```bash
python3 tools/unit_art/unit.py export art/lumen-kestrel
bash tools/unit_art/test.sh
```

打开 [机身](../../art/lumen-kestrel/body.aseprite) 或 [武器](../../art/lumen-kestrel/weapon.aseprite) 修改并保存，再运行 export。[预览板](../../build/unit_art/lumen-kestrel/preview.png) 从左到右为 0°、27°、90°，两排分别为黄队和红队，下方是缩略图与像素放大图。full.png 为静态装配图。预览基于本机 desktop.jar 的 Pal.darkerMetal 和 Pixmaps.outline，半径 3 px。两张预览均不入包。

## 创建新单位

```bash
cp tools/unit_art/kestrel.json art/scout.json
# 编辑 art/scout.json，把 name 改成 lumen-scout，调整画布、挂点和形状
python3 tools/unit_art/unit.py init art/scout.json
python3 tools/unit_art/unit.py export art/lumen-scout
```

- body、weapon 分别是机身和武器的偶数像素宽高。每个多边形以颜色名或 bevel 开头，余下数字按 x、y 配对。x 从中轴向右、y 从画布顶向下，自动镜像到左半边。bevel 按上下边缘自动生成亮面和暗面。列表中后面的板件覆盖前面。
- init 只生成一次，遇到已有项目会退出。此后以 Aseprite 源稿为准。export 从项目内 unit.json 读取画布、色表和挂点，不重画 layers。需要按新几何试稿时换 name 另建工程。
- 机身建议保留 frame 骨架、armor 装甲、trim 导线与喷口、cell 队色。必须有一个顶层 cell，只用白色和 #dcc6c6。武器单独画 barrel、housing、rail，中心是旋转轴。可增加其他可见图层。单帧 RGB，透明或完全不透明，四边留 4 px，普通图层使用项目色表。选色可导入 palette.gpl。
- mount 以机身中心为原点，右和上为正，shootY 为炮口相对武器中心向上的距离。按 32 px/格、8 世界单位/格转换，程序打印可填入 Weapon 的参数。枪口移动时同步修正 shootY。自定义缩放、后坐力和自绘队色需在游戏中另验。

## 接入构建

确认 Java 中的单位和武器名称、描边及挂点后，在该单位目录建立空文件 `include-in-mod`。运行 `bash build.sh` 时只将 name.png、name-cell.png、name-weapon.png 放入临时打包目录。同名素材会阻止打包。移除标记即可停用。工具不生成 Java 定义，未适配多套独立武器、腿部或履带动画。

## 环境

Python 3.10+、Pillow、JDK 17+、Steam Mindustry。路径可由 GAME_DIR 指定，目录中需要 jre/desktop.jar。ASEPRITE 可指向已有可执行文件，否则优先用本项目 build/aseprite-cli/aseprite，再查 PATH。脚本清除 DISPLAY 和 WAYLAND_DISPLAY 并始终批处理。

本机已准备好无界面 CLI。重建用 `bash tools/unit_art/setup.sh`，需要 curl、unzip、sha256sum、CMake、Ninja、C/C++ 工具链和 Aseprite 的 Linux 编译依赖。默认 6 路并行，JOBS 可调整。仅本地编译，勿将 build 目录发布。图形编辑另需带界面的 Aseprite。

参考 [Aseprite CLI](https://www.aseprite.org/docs/cli/)、[源码发布](https://github.com/aseprite/aseprite/releases/tag/v1.3.18.7)、[Mindustry 绘图指南](https://github.com/MindustryGame/wiki/blob/master/docs/modding/4-spriting.md) 和 [原版合成流程](https://github.com/Anuken/Mindustry/blob/master/tools/src/mindustry/tools/Generators.java)。
