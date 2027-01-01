# 凋星微尘收集器

`harvester.aseprite` 为 64×64 单帧源稿。底盘 casting 上叠有四角法兰 flanges、四个导流面 scoop-0 到 scoop-3 和中央集尘口 throat。四面分别按右上光源着色，左下侧凹口内壁受光。集尘口位于 (32, 32)，与 ParticleCrafter.ParticleBuild.collect 的吸尘中心重合。

在项目根目录使用无界面 Aseprite 导出。普通构建直接使用导出的 PNG。

```sh
env -u DISPLAY -u WAYLAND_DISPLAY build/aseprite-cli/aseprite -b art/dust-harvester/harvester.aseprite --save-as sprites/dust-harvester.png
bash build.sh
TANK_PREVIEW=collectors PREVIEW_FRAMES=16 bash tests/astral/run.sh
```
