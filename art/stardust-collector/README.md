# 流明晶凝聚器

唯一绘图源稿为 `collector.aseprite`，单帧 64×64 RGBA。使用项目根目录下的无界面 Aseprite 导出。普通构建使用导出的 PNG，无需 Aseprite。

```bash
env -u DISPLAY -u WAYLAND_DISPLAY build/aseprite-cli/aseprite -b --script art/stardust-collector/export.lua
bash build.sh
TANK_PREVIEW=collectors PREVIEW_FRAMES=60 bash tests/astral/run.sh
```

- `bed` 包含井底与斜向导轨。四个聚能爪 `nw`、`ne`、`se`、`sw` 共享底座轴心，各自按右上光源绘制，保留整张画布。
- `gem` 是两支晶体的切面。仅此层导出中心 24×24 区域。`cap` 覆盖导轨外端，`light` 用于四面指示窗。建造图标合并除指示灯外的全部图层。
- `ParticleCrafter.ParticleBuild.condense` 依生产进度控制夹爪行程、成晶和沉降。工作强度控制能量、粒子和指示灯。每个周期 120 游戏刻。预览帧 3 至 62 为一个周期，每帧两刻。
