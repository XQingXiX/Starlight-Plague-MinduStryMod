# 材料加工厂像素稿

25 份 Aseprite 文件覆盖材料加工厂的外壳和机械部件。每格 32 像素，使用 RGB 单帧画布。装配厂、收集器、钻头和发电机各自维护。

## 编辑与导出

图层名以第一个点前的部分标识输出，例如 `bed.casting` 和 `bed.basin` 合并为同一张 `-bed.png`。`base` 对应无后缀贴图。隐藏层也会导出，适合发光遮罩、偏移或旋转的部件。请保持画布中心和图层顺序。部件裁切由 `export.lua` 控制。导出器会引用原有的晶体、培养物和物料图层来组合图标。

在项目根目录执行以下命令。可执行文件可换成支持 Lua 的 Aseprite。

```sh
env -u DISPLAY -u WAYLAND_DISPLAY build/aseprite-cli/aseprite -b --script art/factories/export.lua > build/factory-outputs.txt
diff -u art/factories/outputs.txt build/factory-outputs.txt
```

只有新增或移除输出时才需同步清单。常规构建直接打包已导出的 PNG。`tools/render_svg.py` 跳过清单中的同名旧稿，其余 SVG 仍参与构建。

## 游戏预览

```sh
TANK_PREVIEW=factory-art PREVIEW_FRAMES=96 bash tests/astral/run.sh
```

隔离客户端的第 3 帧展示建造栏图标，第 4 帧起展示供料状态。培养床使用预设进度，避免在测试地图种植菌毯。预览用于查看外观和图层对齐。
