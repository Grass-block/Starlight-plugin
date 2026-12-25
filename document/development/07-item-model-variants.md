# 自定义物品模型绑定

`starlight-customization` 注册 `CustomItemModelService`。`CustomBlockService` 注册物品或方块时通过内部 APM 通道 `starlight:custom-item:register` 通知模型服务；`CustomItem.render()` 通过 `starlight:custom-item:render` 将生成的序号写入 ItemStack 的 CustomModelData。这两个通道使用 `ListedBroadcastEvent`，参数分别为 `[CustomItem]` 和 `[CustomItem, ItemStack]`。

默认模型位置由 ID 生成：普通物品为 `starlight:item/<id>`，方块物品为 `starlight:block/<id>`。带命名空间的 ID 保留其命名空间。覆盖 `CustomItem.getModelLocation()` 可以引用已有的其他模型，例如 `example:block/elevator`；绑定生成器不会创建模型几何或纹理，也不会改变已放置方块的 blockstate。

## 分配与持久化

每个基础物品材质拥有独立 registry，例如 `minecraft:paper` 和 `minecraft:stick` 都从 1 开始。ID 第一次使用时分配下一个序号；重复注册和修改模型路径复用原序号。映射写入插件目录的 `customization/item-models/registry/<namespace>/<item>.json`，重启后继续分配，卸载模块也不会回收序号。不要删除 registry，否则已有物品中的数值可能失去原绑定。

服务启动会补录已注册的自定义物品。其他模块也可以直接调用：

```java
var service = CustomItemModelService.instance();
var binding = service.register(Material.PAPER, "example:ticket", "example:item/ticket");
var customModelData = binding.value();
```

通过 `registry(material)` 查询已有映射。调用服务的 `register(...)` 分配序号并更新输出文件。

## 输出格式

服务自动在 `customization/item-models` 下输出两种文件：

- `legacy-variants/assets/<namespace>/models/item/<item>.json`：1.21.3 及以前的 `overrides` 片段，predicate 为数值 `custom_model_data`。必须将它合入原物品模型，不能直接覆盖原模型，否则会丢失 parent、纹理等信息。
- `modern/assets/<namespace>/items/<item>.json`：1.21.4+ 的 `minecraft:range_dispatch`，读取 `minecraft:custom_model_data` 的第 0 个 float，并以原版 `namespace:item/<item>` 模型作为默认 fallback。

将原始旧版模型放入 `originals/legacy/assets/<namespace>/models/item/<item>.json`，服务注册模型时会自动生成可直接使用的 `legacy/assets/<namespace>/models/item/<item>.json`。将原始新版定义放入 `originals/modern/assets/<namespace>/items/<item>.json`，服务会以原始 `model` 节点作为 fallback，保留弓、盾牌等物品的特殊显示规则。更新原始文件后重启服务即可重新生成。

也可以调用 `service.export(material, legacyOriginal, modernOriginal, output)` 输出两份完整绑定。旧版保留原始属性和 overrides，新版保留原始 fallback。请使用尚未合并本服务绑定的源文件，避免重复叠加。

两种输出供对应版本的资源包分别使用。普通原版物品没有 CustomModelData 时走默认模型；自定义模型引用的几何和纹理文件需要由资源包提供。
