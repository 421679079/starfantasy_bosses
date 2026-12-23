# Third-Party Notices

This file lists third-party code and asset notices for Star Fantasy Bosses.

## 骑杖突进 / Staff ride

The `staff_dash` riding tracks in `staff_ysm.json` and `staff_vanilla.json` adapt
the `fly` animation from the YSM built-in model 魔法酒狐 (`wine_fox/05_magical`),
credited to [星海境](https://space.bilibili.com/66634439). The motion was retargeted
to both rigs with adjusted hand placement, seating, pitch and timing.
These adapted tracks are distributed under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/).

## Touhou Little Maid

Yaya adapts crop search, harvesting, planting, fish bite timing and the optional
Aquaculture integration from Touhou Little Maid 1.5.3 for Forge 1.20.1 by
tartaric_acid. The original MIT
license for the code is included at `META-INF/licenses/touhoulittlemaid-MIT.txt`.
Source: https://github.com/TartaricAcid/TouhouLittleMaid

## YSM CC0 Built-in Assets

The independent Mirror Boss renderer bundles the Steve/Alex segmented geometry and
animation JSON files from Yes Steve Model 2.6.5's `default`, `misc/2_steve` and
`misc/1_alex` built-in packs. Each pack's `ysm.json` declares `CC 0`.
License: CC0 1.0 Universal, https://creativecommons.org/publicdomain/zero/1.0/ .
Original authors, per-pack metadata, source paths and asset SHA-256 hashes are
preserved in `assets/starfantasy_bosses/mirror_blade/cc0/provenance.json`.
No YSM runtime code is bundled by this asset adaptation.

## LegacyYSM / Yes Steve Model

- **Project:** LegacyYSM / Yes Steve Model
- **Repository:** https://github.com/YesSteveModel/LgeacyYSM
- **License:** BSD 3-Clause License
- **Used for:** Mirror Boss optional Yes Steve Model compatibility. The compatibility bridge reflects into Yes Steve Model to read the target player's selected YSM model and texture, synchronize model state, and render the Mirror Boss through YSM's player model renderer when the optional mod is installed.
- **Bundling note:** Yes Steve Model is not bundled in this mod. It is an optional compatibility target.

BSD 3-Clause License

Copyright (c) 2025, Yes Steve Model Dev Group
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this
   list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice,
   this list of conditions and the following disclaimer in the documentation
   and/or other materials provided with the distribution.

3. Neither the name of the copyright holder nor the names of its
   contributors may be used to endorse or promote products derived from
   this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

## SlashBlade: Resharped

Source: https://github.com/0999312/SlashBlade_Resharped

Adapted combo-state timing and optional animation compatibility from 1.9.65. The upstream PMD/VMD resources are no longer bundled. Fallback human geometry, animations and weapon locators now use the separately licensed YSM CC0 assets described above. Asset credits are recorded in CREDITS.md.

MIT License

Copyright (c) 2024 M Mysterious Mountain Forging-shop Group

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
