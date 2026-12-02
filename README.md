# TaCZ: Night Ops

**English** | [繁體中文](#繁體中文)

> A lightweight, tactical night-warfare attachment addon mod for **[Timeless and Classics Zero (TaCZ)](https://modrinth.com/mod/timeless-and-classics-zero)** on **Minecraft 1.20.1 (Forge)**.
>
> Built as a single `.jar` with custom 3D attachment models, Gun Smith Table recipes, and night-combat mechanics that seamlessly share attachment slots with official and third-party TaCZ gun packs.

---

## ✦ Features

### 1. Tactical Flashlights (Mounted on Laser Rail Slot `"type": "laser"`)
Automatically compatible with almost all official and third-party rifles, SMGs, shotguns, and pistols via the `#tacz:ar_laser` and `#tacz:pistol_laser` tags. Built with a compact **true-octagon cylindrical 3D model** that hugs the rail without obstructing your sights. Both the light beam and lens glare are bound directly to the weapon's attachment bone, moving in sync during weapon inspection, reloading, and aiming.

* **M600 Tactical Flashlight (`tacz_nightops:tactical_flashlight`) — Standard Constant-On**
  * Features a constant-on toggle (default key: **`H`**), without strobe functionality, at a lighter crafting cost.
  * When switched on, observers looking directly at the muzzle see the same bright flashlight lens glare as the strobe variant's constant-on mode.
* **SF-X9 Strobe Flashlight (`tacz_nightops:strobe_flashlight`) — Tactical Suppression**
  * **Constant-On Toggle (default key: `H`)**: Toggles the tactical flashlight on/off (state saved in weapon NBT).
  * **High-Frequency Strobe Suppression (default key: `G`)**: Triggers a **1.5-second 10Hz high-frequency strobe burst** (with capacitor recharge cooldown). Affects only mobs (breaks aggro, applies Slowness & Blindness) and players (bright white flash overlay + brief Blindness) who are within the forward cone, unobstructed by blocks, and **directly facing the wielder**.

### 2. 3-Color Fluorescent Glow Tracers (Mounted on Ammo Mod Slot `"type": "extended_mag"`)
Retains Tier-3 extended magazine capacity and works with all firearms supporting special ammo types:
* **Fluorescent Cyan-Green Glow Tracer (`tacz_nightops:ammo_mod_glow_tracer`)**
* **Fluorescent Bright Yellow Glow Tracer (`tacz_nightops:ammo_mod_glow_tracer_yellow`)**
* **Fluorescent Bright Red Glow Tracer (`tacz_nightops:ammo_mod_glow_tracer_red`)**

**Night-Warfare Effects**:
* **Enhanced Fluorescent Tracers (Clear Sight Picture)**: Overrides and thickens TaCZ's native tracer renderer, filtering out close-range particles so they never block your reticle while displaying vivid, high-saturation glowing trails at distance.
* **Color-Matched Fluorescent Bullet Holes**: When bullets strike walls, floors, or ceilings, they leave behind glowing fluorescent bullet holes and subtle light flecks matching the tracer color (cyan-green / bright yellow / bright red).

---

## 🛠 Crafting & Commands

All attachments can be crafted directly at the **TaCZ Gun Smith Table**, or obtained via commands:

```mcfunction
/give @s tacz:attachment{AttachmentId:"tacz_nightops:tactical_flashlight"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:strobe_flashlight"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:ammo_mod_glow_tracer"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:ammo_mod_glow_tracer_yellow"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:ammo_mod_glow_tracer_red"}
```

---

## 📥 Download & Installation

1. Download the latest `tacz_nightops-forge-1.20.1-1.0.0.jar` from the **[Releases page](https://github.com/vtlinneverdie-max/tacz-night-ops/releases)**.
2. Place the `.jar` file into your `.minecraft/mods/` folder (requires **Minecraft 1.20.1 Forge** and **TaCZ `1.1.4+`**).

---

## 📦 Building from Source

```bash
./gradlew build
```

The compiled mod `.jar` will be output to `build/libs/tacz_nightops-forge-1.20.1-1.0.0.jar`.

---

## 📄 License

This project is licensed under **[Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)](./LICENSE)**:
* ✅ **Free to download, use, share, and include in modpacks**
* ✅ **Attribution required** (credit the original author `vtlinneverdie-max` and link back to this project)
* ❌ **Non-commercial use only**

---

# 繁體中文

## TaCZ: Night Ops（夜戰戰術擴充）

> 專為 **Minecraft 1.20.1 (Forge)** 與 **《永恆槍械工坊：零 (TaCZ)》** 打造的夜戰戰術配件擴充模組，單一 `.jar` 內建配件 3D 模型、槍械工作台配方與戰鬥機制，無縫共用原版與第三方槍包槽位。

---

### ✦ 新增戰術配件

#### 1. 戰術槍燈系列（安裝於雷射導軌槽 `"type": "laser"`）
透過 `#tacz:ar_laser` 與 `#tacz:pistol_laser` 標籤自動支援幾乎所有原版與第三方槍包步槍、衝鋒槍、霰彈槍與手槍。採用**正八邊形圓筒立體建模**，緊貼導軌不擋視野，且光束與燈頭強光直接綁定於槍身配件骨骼，檢視武器、換彈與瞄準皆會隨槍口同步移動。

* **M600 戰術手電筒 (`tacz_nightops:tactical_flashlight`) —— 標準常亮版**
  * 僅具備常亮開關功能（預設 **`H` 鍵**），無爆閃能力，造價較輕量。
  * 開燈時，直視槍口的觀察者可見與爆閃版常亮模式一致的手電筒照射亮點。
* **SF-X9 爆閃戰術手電 (`tacz_nightops:strobe_flashlight`) —— 戰術壓制版**
  * **常亮開關（預設 `H` 鍵）**：切換常駐戰術槍燈（狀態記憶於槍枝 NBT）。
  * **高頻爆閃壓制（預設 `G` 鍵）**：觸發 **1.5 秒 10Hz 高頻強光爆閃**（附帶電容充能冷卻），僅對位於前方錐形範圍內、無障礙物遮擋且**正面向持槍者直視**的怪物（中斷仇恨與緩速失明）及玩家（畫面強光白盲遮罩＋短暫失明）生效。

#### 2. 三色螢光夜光彈系列（安裝於彈藥改裝槽 `"type": "extended_mag"`）
保留 3 級擴容彈匣容量，相容所有支援特殊彈種的槍械：
* **螢光青綠夜光彈 (`tacz_nightops:ammo_mod_glow_tracer`)**
* **螢光亮黃夜光彈 (`tacz_nightops:ammo_mod_glow_tracer_yellow`)**
* **螢光亮紅夜光彈 (`tacz_nightops:ammo_mod_glow_tracer_red`)**

**特種夜戰效果**：
* **100% 強化螢光彈道（零遮擋視野）**：覆寫並加粗 TaCZ 原生曳光渲染器，近距離過濾粒子不遮擋準星，遠距離展開對應色系的高飽和螢光尾跡。
* **同色系螢光彈孔（Fluorescent Bullet Holes）**：子彈擊中牆面、地板或天花板時，會在表面留下持續發光的對應色系（青綠／亮黃／亮紅）螢光彈孔與微光點。

---

### 🛠 合成與測試指令

所有配件皆可直接在 **TaCZ 槍械工作台（Gun Smith Table）** 合成，也可透過指令直接取得：

```mcfunction
/give @s tacz:attachment{AttachmentId:"tacz_nightops:tactical_flashlight"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:strobe_flashlight"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:ammo_mod_glow_tracer"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:ammo_mod_glow_tracer_yellow"}
/give @s tacz:attachment{AttachmentId:"tacz_nightops:ammo_mod_glow_tracer_red"}
```

---

### 📥 下載與安裝

1. 前往本專案的 **[Releases 頁面](https://github.com/vtlinneverdie-max/tacz-night-ops/releases)** 下載最新版本的 `tacz_nightops-forge-1.20.1-1.0.0.jar`。
2. 將 `.jar` 放入 `.minecraft/mods/` 資料夾（需搭配 **Minecraft 1.20.1 Forge** 與 **TaCZ `1.1.4+`**）。

---

### 📦 開發與編譯環境

```bash
./gradlew build
```

編譯完成的可發佈模組位於 `build/libs/tacz_nightops-forge-1.20.1-1.0.0.jar`。

---

### 📄 授權條款

本專案採用 **[Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)](./LICENSE)**（創用 CC 姓名標示-非商業性 4.0 國際）授權：
* ✅ **可以自由下載、使用、分享與納入整合包**
* ✅ **必須註明原作者 (`vtlinneverdie-max`) 與本專案出處**
* ❌ **禁止任何商業用途**
