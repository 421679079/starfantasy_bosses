## 用数据包给其他物品添加特殊武器能力

例如想要将物品 ID 为 `othermod:weapons/ice_staff`的物品改造成法杖，文件就放在 `data/othermod/starfantasy_weapons/weapons/ice_staff.json`，内容如下。

```json
{
  "parent": "starfantasy_bosses:staff",
  "effect_color": "#80CFFF"
}
```

| parent 值 | 连段 | 内置示例 |
| --- | --- | --- |
| `starfantasy_bosses:staff` | 法杖 | [造梦者](src/main/resources/data/starfantasy_bosses/starfantasy_weapons/dream_maker.json) |
| `starfantasy_bosses:spear` | 长枪 | [下界合金长枪](src/main/resources/data/starfantasy_bosses/starfantasy_weapons/netherite_spear.json) |
| `starfantasy_bosses:halberd` | 战戟 | [下界合金战戟](src/main/resources/data/starfantasy_bosses/starfantasy_weapons/netherite_halberd.json) |

**只想增加格挡功能，不改变连段**

整个物品文件写成下面这样

```json
{"allow_guard": true}
```

需要注意的是，三种武器默认都允许格挡，可在物品文件里加 `"allow_guard": false` 关闭，带连段或单独开启格挡的武器在主手时会限制副手主动使用。

**颜色与覆盖顺序**  
`effect_color` 使用六位十六进制 RGB。物品栈上的整数 NBT`StarFantasyEffectColor` 优先级最高。启用示例后可用 `/give @s minecraft:stick{StarFantasyEffectColor:16711680}` 单独测试红色特效。

同一路径的 JSON 由最高优先级的数据包整份覆盖。修改内置武器时记得保留需要的 `parent`。若重载失败，先检查颜色格式、布尔值是否误加引号、父预设是否存在，以及预设间是否循环引用。可对照[内置默认值](src/main/resources/data/starfantasy_bosses/starfantasy_weapon_defaults)和[物品配置](src/main/resources/data/starfantasy_bosses/starfantasy_weapons)。

## 娅娅可用指令

| 指令 | 权限 | 效果 |
| --- | --- | --- |
| `/yaya find` | 普通玩家 | 查询自己领养的娅娅所在维度和坐标 |
| `/yaya follow` | 普通玩家 | 将娅娅传送到身边并切换为跟随 |
| `/yaya mind 80` | OP | 设置娅娅的心情 |
| `/yaya remove` | OP | 移除自己的娅娅 |

## 许可证

原创代码采用 [MIT 许可证](LICENSE)。原创美术资源保留所有权利，单独授权及第三方内容遵循各自条款。详见[署名](CREDITS.md)与[第三方声明](THIRD_PARTY_NOTICES.md)。
