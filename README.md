# TaCZ: Night Ops（夜戰戰術擴充）

> A lightweight, tactical night-warfare attachment addon mod for **[Timeless and Classics Zero (TaCZ)](https://modrinth.com/mod/timeless-and-classics-zero)** on **Minecraft 1.20.1 (Forge)**.
>
> 專為 **《永恆槍械工坊：零 (TaCZ)》** 打造的夜戰戰術配件擴充模組，單一 `.jar` 內建配件模型、槍械工作台配方與戰鬥機制，無縫共用原版與第三方槍包槽位。

---

## ✦ 新增戰術配件 (Features)

### 1. SF-X9 爆閃戰術手電 (`tacz_nightops:strobe_flashlight`)
* **安裝槽位**：雷射指示器槽（`"type": "laser"`，已移除原版雷射線），透過 `#tacz:ar_laser` 與 `#tacz:pistol_laser` 標籤自動支援幾乎所有原版與第三方槍包步槍、衝鋒槍、霰彈槍與手槍。
* **槍身骨骼動畫同步**：光束與燈頭強光直接綁定於配件 3D 模型骨骼，無論**檢視武器、換彈、開鏡或奔跑**，燈光皆會隨槍口同步移動。
* **雙按鍵獨立控制**：
  * **常亮槍燈開關（預設 `H` 鍵）**：開啟戰術槍燈（記憶於槍枝 NBT），其他玩家（或第三人稱正面視角）直視槍口時會看到隨角度放大的**強光照射亮點與十字星芒（Dazzle Glare）**，且不產生方塊光照殘影。
  * **高頻爆閃壓制（預設 `G` 鍵）**：觸發 **1.5 秒 10Hz 高頻強光爆閃**（附帶電容充能冷卻）。
* **視線與面向雙重判定（Directional Cone & Facing Check）**：
  * 只有位於前方錐形光束範圍內、無障礙物遮擋，且**正面向持槍者方向直視**的目標才會受影響（背身可規避）。
  * **對怪物（PVE）**：立即中斷索敵仇恨與尋路導航，並附加失明、緩速與虛弱壓制。
  * **對玩家（PVP）**：觸發高頻強光白盲畫面閃爍遮罩（Strobe Glare Overlay）與短暫失明。

### 2. 螢光夜光曳光彈 (`tacz_nightops:ammo_mod_glow_tracer`)
* **安裝槽位**：彈藥改裝槽（與穿甲彈、燃燒彈同槽，保留 3 級擴容彈匣容量），相容所有支援特殊彈種的槍械。
* **特種夜戰效果**：
  * **100% 強制螢光彈道**：覆寫 TaCZ 原生曳光渲染器，每一發射出的子彈皆帶有高飽和青綠螢光曳光束與粒子尾跡。
  * **命中螢光標記（Phosphor Target Marking）**：擊中敵人時塗覆冷光磷粉，使其輪廓在黑暗與煙霧中持續發光（`Glowing` 效果）。
  * **彈著點微光照明**：子彈擊中方塊表面時迸發螢光粒子，並短暫照亮落點周圍暗處。

---

## 🛠 合成與測試指令 (Crafting & Commands)

兩款配件皆可直接在 **TaCZ 槍械工作台（Gun Smith Table）** 合成，也可透過指令直接取得測試：

```mcfunction
/give @s tacz:attachment{AttachmentId:"tacz_nightops:strobe_flashlight"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:ammo_mod_glow_tracer"}
```

---

## 📦 開發與編譯環境 (Building from Source)

本專案採用標準 **ForgeGradle 6 (Minecraft 1.20.1 / Java 17)** 架構，透過 Modrinth Maven 自動拉取 TaCZ 依賴，無需手動放入外部 `.jar`：

```bash
./gradlew build
```

編譯完成的可發佈模組位於 `build/libs/tacz_nightops-forge-1.20.1-1.0.0.jar`，直接放入 `.minecraft/mods/`（需搭配 TaCZ `1.1.4+`）即可遊玩。

---

## 📄 License

Licensed under the [MIT License](./LICENSE).
