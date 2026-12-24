#!/usr/bin/env python3
"""一键重新生成《铜芯》Brassheart 的全部程序化资源。

依次执行：
  1) tools/gen_textures.py     —— 物品/方块/状态图标/旧版机甲贴图
  2) tools/gen_mech_model.py   —— v0.4 高密度机甲：mech.png、mech_glow.png、MechModel.java

依赖：Python 3.10+、numpy、pillow。输出是确定性的：重复运行得到逐字节一致的文件。
仓库已提交生成结果，只有在你修改了生成器或想重建贴图时才需要运行本脚本。
"""
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))


def run(script: str) -> None:
    path = os.path.join(HERE, script)
    print(f"[gen_assets] >>> {script}")
    rc = subprocess.call([sys.executable, path])
    if rc != 0:
        raise SystemExit(f"[gen_assets] {script} 失败，退出码 {rc}")


def main() -> None:
    run("gen_textures.py")
    run("gen_mech_model.py")
    print("[gen_assets] 全部资源已生成。")


if __name__ == "__main__":
    main()